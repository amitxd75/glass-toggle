package com.amitxd.glasstoggle.adb;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

final class CertUtil {
    private CertUtil() {}

    static X509Certificate createSelfSigned(PrivateKey priv, PublicKey pub, String cn) throws Exception {
        byte[] version = derWrap(0xA0, derInt(BigInteger.valueOf(2)));
        byte[] serial = derInt(BigInteger.valueOf(System.currentTimeMillis()));
        byte[] sigAlg = derSeq(derOid("1.2.840.113549.1.1.11"), new byte[]{0x05, 0x00});
        byte[] dn = derSeq(derSet(derSeq(derOid("2.5.4.3"), derUtf8(cn))));
        byte[] validity = derSeq(
                derUtcTime(new Date(System.currentTimeMillis() - 86400_000L)),
                derUtcTime(new Date(System.currentTimeMillis() + 3650L * 86400_000L)));
        byte[] tbs = derSeq(version, serial, sigAlg, dn, validity, dn, pub.getEncoded());

        Signature sig = Signature.getInstance("SHA256withRSA");
        sig.initSign(priv);
        sig.update(tbs);
        byte[] certDer = derSeq(tbs, sigAlg, derBitString(sig.sign()));
        return (X509Certificate) CertificateFactory.getInstance("X.509")
                .generateCertificate(new ByteArrayInputStream(certDer));
    }

    private static byte[] derSeq(byte[]... parts) throws IOException { return derWrap(0x30, concat(parts)); }
    private static byte[] derSet(byte[]... parts) throws IOException { return derWrap(0x31, concat(parts)); }
    private static byte[] derInt(BigInteger v) throws IOException { return derWrap(0x02, v.toByteArray()); }
    private static byte[] derUtf8(String s) throws IOException { return derWrap(0x0C, s.getBytes(StandardCharsets.UTF_8)); }

    private static byte[] derUtcTime(Date d) throws IOException {
        SimpleDateFormat fmt = new SimpleDateFormat("yyMMddHHmmss'Z'", Locale.US);
        fmt.setTimeZone(TimeZone.getTimeZone("UTC"));
        return derWrap(0x17, fmt.format(d).getBytes(StandardCharsets.US_ASCII));
    }

    private static byte[] derBitString(byte[] bytes) throws IOException {
        byte[] body = new byte[bytes.length + 1];
        System.arraycopy(bytes, 0, body, 1, bytes.length);
        return derWrap(0x03, body);
    }

    private static byte[] derOid(String oid) throws IOException {
        String[] parts = oid.split("\\.");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(Integer.parseInt(parts[0]) * 40 + Integer.parseInt(parts[1]));
        for (int i = 2; i < parts.length; i++) {
            long v = Long.parseLong(parts[i]);
            byte[] buf = new byte[10];
            int idx = buf.length - 1;
            buf[idx--] = (byte) (v & 0x7F);
            v >>= 7;
            while (v > 0) {
                buf[idx--] = (byte) ((v & 0x7F) | 0x80);
                v >>= 7;
            }
            out.write(buf, idx + 1, buf.length - idx - 1);
        }
        return derWrap(0x06, out.toByteArray());
    }

    private static byte[] derWrap(int tag, byte[] content) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(tag);
        int len = content.length;
        if (len < 0x80) {
            out.write(len);
        } else if (len < 0x100) {
            out.write(0x81);
            out.write(len);
        } else {
            out.write(0x82);
            out.write((len >> 8) & 0xFF);
            out.write(len & 0xFF);
        }
        out.write(content);
        return out.toByteArray();
    }

    private static byte[] concat(byte[]... parts) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (byte[] p : parts) out.write(p);
        return out.toByteArray();
    }
}
