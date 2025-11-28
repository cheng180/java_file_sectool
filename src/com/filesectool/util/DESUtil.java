package com.filesectool.util;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

public class DESUtil {
    // 使用推荐的完整 transformation，兼容性好
    private static final String TRANSFORMATION = "DESede/ECB/PKCS5Padding";
    private static final String ALGORITHM = "DESede";

    /**
     * 加密
     * @param key  长度应为 24 字节
     * @param src  原始数据
     * @return     密文，异常时返回 null
     */
    public static byte[] enCode(byte[] key, byte[] src) {
        try {
            SecretKey deskey = new SecretKeySpec(key, ALGORITHM);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, deskey);
            return cipher.doFinal(src);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 解密
     * @param key 长度应为 24 字节
     * @param src 密文
     * @return    明文，异常时返回 null
     */
    public static byte[] deCode(byte[] key, byte[] src) {
        try {
            SecretKey deskey = new SecretKeySpec(key, ALGORITHM);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, deskey);
            return cipher.doFinal(src);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}
