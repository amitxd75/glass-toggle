package com.amitxd.glasstoggle.adb;

import android.content.Context;
import android.os.Build;
import io.github.muntashirakon.adb.AbsAdbConnectionManager;
import io.github.muntashirakon.adb.AdbStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public final class AdbManager extends AbsAdbConnectionManager {
    private static final String KEY_FILE = "adb_priv.pk8";
    private static final String CERT_FILE = "adb_cert.der";
    private static AdbManager instance;

    private final PrivateKey privateKey;
    private final X509Certificate certificate;

    private AdbManager(Context ctx) throws Exception {
        File keyF = new File(ctx.getFilesDir(), KEY_FILE);
        File certF = new File(ctx.getFilesDir(), CERT_FILE);
        if (keyF.exists() && certF.exists()) {
            this.privateKey = KeyFactory.getInstance("RSA")
                    .generatePrivate(new PKCS8EncodedKeySpec(Files.readAllBytes(keyF.toPath())));
            this.certificate = (X509Certificate) CertificateFactory.getInstance("X.509")
                    .generateCertificate(new ByteArrayInputStream(Files.readAllBytes(certF.toPath())));
        } else {
            KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA");
            kpg.initialize(2048);
            KeyPair kp = kpg.generateKeyPair();
            this.privateKey = kp.getPrivate();
            this.certificate = CertUtil.createSelfSigned(kp.getPrivate(), kp.getPublic(), "GlassToggle");
            Files.write(keyF.toPath(), this.privateKey.getEncoded());
            Files.write(certF.toPath(), this.certificate.getEncoded());
        }
        setApi(Build.VERSION.SDK_INT);
        setHostAddress("127.0.0.1");
        setTimeout(10, TimeUnit.SECONDS);
        setThrowOnUnauthorised(true);
    }

    public static synchronized AdbManager get(Context ctx) throws Exception {
        if (instance == null) {
            instance = new AdbManager(ctx.getApplicationContext());
        }
        return instance;
    }

    @Override protected PrivateKey getPrivateKey() { return privateKey; }
    @Override protected Certificate getCertificate() { return certificate; }
    @Override protected String getDeviceName() { return "GlassToggle"; }

    public String execShell(String cmd) throws Exception {
        try (AdbStream stream = openStream("shell:" + cmd)) {
            InputStream in = stream.openInputStream();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            try {
                int n;
                while ((n = in.read(buf)) != -1) {
                    out.write(buf, 0, n);
                }
            } catch (IOException e) {
                if (!isStreamClosed(e)) throw e;
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            if (isStreamClosed(e)) return "";
            throw e;
        }
    }

    private static boolean isStreamClosed(IOException e) {
        String msg = e.getMessage();
        return msg != null && msg.toLowerCase(Locale.US).contains("stream closed");
    }
}
