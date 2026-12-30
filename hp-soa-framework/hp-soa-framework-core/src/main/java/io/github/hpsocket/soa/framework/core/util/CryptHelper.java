package io.github.hpsocket.soa.framework.core.util;

import org.bouncycastle.asn1.gm.GMNamedCurves;
import org.bouncycastle.asn1.x9.X9ECParameters;
import org.bouncycastle.crypto.AsymmetricCipherKeyPair;
import org.bouncycastle.crypto.engines.SM2Engine;
import org.bouncycastle.crypto.generators.ECKeyPairGenerator;
import org.bouncycastle.crypto.params.*;
import org.bouncycastle.crypto.signers.SM2Signer;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.bouncycastle.util.encoders.Hex;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.io.UnsupportedEncodingException;
import java.math.BigInteger;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.security.*;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

/** <b>编解码、加解密帮助类</b> */
public class CryptHelper
{
    /** AES 密匙长度 */
    public static final int AES_KEY_SIZE        = 128;
    /** DES 密匙长度 */
    public static final int DES_KEY_SIZE        = 56;
    /** 加密模式 */
    public static final int ENCRYPT_MODE        = Cipher.ENCRYPT_MODE;
    /** 解密模式 */
    public static final int DECRYPT_MODE        = Cipher.DECRYPT_MODE;
    /** 默认字符集（UTF-8） */
    public static final String DEFAULT_ENCODING = GeneralHelper.DEFAULT_CHARSET;
    /** 加密方法：MD5 */
    public static final String MD5              = "MD5";
    /** 加密方法：SHA */
    public static final String SHA              = "SHA";
    /** 加密方法：SHA-1 */
    public static final String SHA_1            = "SHA-1";
    /** 加密方法：SHA-256 */
    public static final String SHA_256          = "SHA-256";
    /** 加密方法：AES */
    public static final String AES              = "AES";
    /** 加密方法：DES */
    public static final String DES              = "DES";
    /** 加密方法：RSA */
    public static final String RSA              = "RSA";
    
    private static final String SEC_RAN_ALG     = "SHA1PRNG";

    private static final int DEFAULT_RSA_KEY_SIZE   = 2048;

    private static final String DEFAULT_RSA_SIGN_ALGORITHM  = "SHA256withRSA";

    private static final String DEFAULT_RSA_CIPHER          = "RSA/ECB/PKCS1Padding";
    
    private static final String MYSQL_CIPHER                = "AES/ECB/PKCS5Padding";

    private static final String SM2_GM_NAME_CURVES          = "sm2p256v1";

    private static final byte SM2_ENC_CONTENT_PREFIX        = 0x04;

    private static final ECDomainParameters DOMAIN_PARAMS;

    static {
        Security.addProvider(new BouncyCastleProvider());
        X9ECParameters spec = GMNamedCurves.getByName(SM2_GM_NAME_CURVES);
        DOMAIN_PARAMS = new ECDomainParameters(spec.getCurve(), spec.getG(), spec.getN(), spec.getH());
    }

    /** byte[] -> 十六进制字符串 (小写) */
    public final static String bytes2HexStr(byte[] bytes)
    {
        return bytes2HexStr(bytes, false);
    }
    
    /** byte[] -> 十六进制字符串 */
    public final static String bytes2HexStr(byte[] bytes, boolean capital)
    {
        StringBuilder sb = new StringBuilder();
        
        for(byte b : bytes)
            sb.append(byte2Hex(b, capital));
        
        return sb.toString();
    }

    /** byte -> 十六进制双字符 (小写) */
    public final static char[] byte2Hex(byte b)
    {
        return byte2Hex(b, false);
    }

    /** byte -> 十六进制双字符 */
    public final static char[] byte2Hex(byte b, boolean capital)
    {
        byte bh    = (byte)(b >>> 4 & 0xF);
        byte bl    = (byte)(b & 0xF);

        return new char[] {halfByte2Hex(bh, capital), halfByte2Hex(bl, capital)};
    }
    
    /** 半 byte -> 十六进制单字符 (小写) */
    public final static char halfByte2Hex(byte b)
    {
        return halfByte2Hex(b, false);
    }
    
    /** 半 byte -> 十六进制单字符 */
    public final static char halfByte2Hex(byte b, boolean capital)
    {
        return (char)(b <= 9 ? b + '0' : (capital ? b + 'A' - 0xA : b + 'a' - 0xA));
    }
    
    /** 十六进制字符串 -> byte[] */
    public final static byte[] hexStr2Bytes(String str)
    {
        int length = str.length();
        
        if(length % 2 != 0)
        {
            str = "0" + str;
            length = str.length();
        }
        
        byte[] bytes = new byte[length / 2];
        
        for(int i = 0; i < bytes.length; i++)
            bytes[i] = hex2Byte(str.charAt(2 * i), str.charAt(2 * i + 1));
        
        return bytes;
    }

    /** 十六进制双字符 -> byte */
    public final static byte hex2Byte(char ch, char cl)
    {
        byte bh    = hex2HalfByte(ch);
        byte bl    = hex2HalfByte(cl);
        
        return (byte)((bh << 4) + bl);
    }
    
    /** 十六进制单字符 -> 半 byte */
    public final static byte hex2HalfByte(char c)
    {
        return (byte)(c <= '9' ? c - '0' : (c <= 'F' ? c - 'A' + 0xA : c - 'a' + 0xA));
    }
    
    /** 使用默认字符集对字符串编码后再进行 MD5 加密 */
    public final static String md5(String input)
    {
        return md5(input, null);
    }
    
    /** 使用指定字符集对字符串编码后再进行 MD5 加密 */
    public final static String md5(String input, String charset)
    {
        return encode(getMd5Digest(), input, charset);
    }
    
    /** MD5 加密 */
    public final static byte[] md5(byte[] input)
    {
        MessageDigest algorithm = getMd5Digest();
        return encode(algorithm, input);
    }
    
    /** 使用默认字符集对字符串编码后再进行 SHA 加密 */
    public final static String sha(String input)
    {
        return sha(input, null);
    }
    
    /** 使用指定字符集对字符串编码后再进行 SHA 加密 */
    public final static String sha(String input, String charset)
    {
        return encode(getShaDigest(), input, charset);
    }
    
    /** 使用默认字符集对字符串编码后再进行 SHA-{X} 加密，其中 {X} 由 version 参数指定 */
    public final static String sha(String input, int version)
    {
        return sha(input, null, version);
    }
    
    /** 使用指定字符集对字符串编码后再进行 SHA-{X} 加密，其中 {X} 由 version 参数指定 */
    public final static String sha(String input, String charset, int version)
    {
        return encode(getShaDigest(version), input, charset);
    }
    
    /** SHA加密 */
    public final static byte[] sha(byte[] input)
    {
        MessageDigest algorithm = getShaDigest();
        return encode(algorithm, input);
    }
    
    /** SHA-{X} 加密，其中 {X} 由 version 参数指定 */
    public final static byte[] sha(byte[] input, int version)
    {
        MessageDigest algorithm = getShaDigest(version);
        return encode(algorithm, input);
    }
    
    /** 使用指定算法对字符串加密 */
    public final static String encode(MessageDigest algorithm, String input)
    {
        return encode(algorithm, input, null);
    }
    
    /** 使用指定字符集对字符串编码后再进行 SHA-{X} 加密，字符串的编码由 charset 参数指定 */
    public final static String encode(MessageDigest algorithm, String input, String charset)
    {
        try
        {
            byte[] bytes    = input.getBytes(safeCharset(charset));
            byte[] output    = encode(algorithm, bytes);
            
            return bytes2HexStr(output);
        }
        catch(UnsupportedEncodingException e)
        {
            throw new RuntimeException(e);
        }
    }
    
    /** 使用指定算法对 byte[] 加密 */
    public final static byte[] encode(MessageDigest algorithm, byte[] input)
    {
        return algorithm.digest(input);
    }
    
    /** 获取 MD5 加密摘要对象 */
    public final static MessageDigest getMd5Digest()
    {
        return getDigest(MD5);
    }
    
    /** 获取 SHA 加密摘要对象 */
    public final static MessageDigest getShaDigest()
    {
        return getDigest(SHA);
    }
    
    /** 获取 SHA-1 加密摘要对象 */
    public final static MessageDigest getSha1Digest()
    {
        return getDigest(SHA_1);
    }
    
    /** 获取 SHA-256 加密摘要对象 */
    public final static MessageDigest getSha256Digest()
    {
        return getDigest(SHA_256);
    }
    
    /** 获取 SHA-{X} 加密摘要对象，其中 {X} 由 version 参数指定 */
    public final static MessageDigest getShaDigest(int version)
    {
        String algorithm = String.format("%s-%d", SHA, version);
        return getDigest(algorithm);
    }
    
    /** 根据加密方法名称获取加密摘要对象 */
    public final static MessageDigest getDigest(String algorithm)
    {
        try
        {
            return MessageDigest.getInstance(algorithm);
        }
        catch(NoSuchAlgorithmException e)
        {
            throw new RuntimeException(e);
        }
    }

    /** 根据加密方法名称和提供者获取加密摘要对象 */
    public final static MessageDigest getDigest(String algorithm, String provider)
    {
        try
        {
            return MessageDigest.getInstance(algorithm, provider);
        }
        catch(NoSuchAlgorithmException e)
        {
            throw new RuntimeException(e);
        }
        catch(NoSuchProviderException e)
        {
            throw new RuntimeException(e);
        }
    }

    /** 根据加密方法名称和提供者获取加密摘要对象 */
    public final static MessageDigest getDigest(String algorithm, Provider provider)
    {
        try
        {
            return MessageDigest.getInstance(algorithm, provider);
        }
        catch(NoSuchAlgorithmException e)
        {
            throw new RuntimeException(e);
        }
    }

    /** URL编码 （使用默认字符集） */
    public final static String urlEncode(String url)
    {
        return urlEncode(url, null);
    }
    
    /** URL编码 （使用指定字符集） */
    public final static String urlEncode(String url, String charset)
    {
        try
        {
            return URLEncoder.encode(url, safeCharset(charset));
        }
        catch(UnsupportedEncodingException e)
        {
            throw new RuntimeException(e);
        }
    }

    /** URL解码 （使用默认字符集） */
    public final static String urlDecode(String url)
    {
        return urlDecode(url, null);
    }
    
    /** URL解码 （使用指定字符集） */
    public final static String urlDecode(String url, String enc)
    {
        try
        {
            return URLDecoder.decode(url, safeCharset(enc));
        }
        catch(UnsupportedEncodingException e)
        {
            throw new RuntimeException(e);
        }
    }

    /** 使用默认字符集对字符串编码后再进行 AES 加密 */
    public final static String aesEncrypt(String content, String password)
    {
        return aesEncrypt(content, null, password);
    }
    
    /** 使用指定字符集对字符串编码后再进行 AES 加密，字符串的编码由 charset 参数指定 */
    public final static String aesEncrypt(String content, String charset, String password)
    {
        return encrypt(AES, AES_KEY_SIZE, content, charset, password);
    }
    
    /** AES 加密 */
    public final static byte[] aesEncrypt(byte[] content, String password)
    {
        return crypt(AES, ENCRYPT_MODE, AES_KEY_SIZE, content, password);
    }
    
    /** AES 解密，并使用默认字符集生成解密后的字符串 */
    public final static String aesDecrypt(String content, String password)
    {
        return aesDecrypt(content, null, password);
    }
    
    /** AES 解密，并使用指定字符集生成解密后的字符串，字符串的编码由 charset 参数指定 */
    public final static String aesDecrypt(String content, String charset, String password)
    {
        return decrypt(AES, AES_KEY_SIZE, content, charset, password);
    }

    /** AES 解密 */
    public final static byte[] aesDecrypt(byte[] content, String password)
    {
        return crypt(AES, DECRYPT_MODE, AES_KEY_SIZE, content, password);
    }

    /** 使用默认字符集对字符串编码后再进行 DES 加密 */
    public final static String desEncrypt(String content, String password)
    {
        return desEncrypt(content, null, password);
    }
    
    /** 使用指定字符集对字符串编码后再进行 DES 加密，字符串的编码由 charset 参数指定 */
    public final static String desEncrypt(String content, String charset, String password)
    {
        return encrypt(DES, DES_KEY_SIZE, content, charset, password);
    }
    
    /** DES 加密 */
    public final static byte[] desEncrypt(byte[] content, String password)
    {
        return crypt(DES, ENCRYPT_MODE, DES_KEY_SIZE, content, password);
    }

    /** DES 解密，并使用默认字符集生成解密后的字符串 */
    public final static String desDecrypt(String content, String password)
    {
        return desDecrypt(content, null, password);
    }
    
    /** DES 解密，并使用指定字符集生成解密后的字符串，字符串的编码由 charset 参数指定 */
    public final static String desDecrypt(String content, String charset, String password)
    {
        return decrypt(DES, DES_KEY_SIZE, content, charset, password);
    }

    /** DES 解密 */
    public final static byte[] desDecrypt(byte[] content, String password)
    {
        return crypt(DES, DECRYPT_MODE, DES_KEY_SIZE, content, password);
    }

    /**
     * 加密字符串
     * 
     * @param method    ：加密方法（AES、DES）
     * @param keysize    ：密匙长度
     * @param content    ：要加密的内容
     * @param charset    ：加密内容的编码字符集
     * @param password    ：密码
     * @return            ：加解密结果
     * @throws GeneralSecurityException    加密失败抛出异常
     */
    public final static String encrypt(String method, int keysize, String content, String charset, String password)
    {
        try
        {
            byte[] bytes  = content.getBytes(safeCharset(charset));
            byte[] output = crypt(method, ENCRYPT_MODE, keysize, bytes, password);
            
            return bytes2HexStr(output);
        }
        catch(UnsupportedEncodingException e)
        {
            throw new RuntimeException(e);
        }
    }
    
    /**
     * 解密字符串
     * 
     * @param method    ：解密方法（AES、DES）
     * @param keysize    ：密匙长度
     * @param content    ：要解密的内容
     * @param charset    ：解密结果的编码字符集
     * @param password    ：密码
     * @return            ：加解密结果
     * @throws GeneralSecurityException    解密失败抛出异常
     */
    public final static String decrypt(String method, int keysize, String content, String charset, String password)
    {
        try
        {
            byte[] bytes    = hexStr2Bytes(content);
            byte[] output    = crypt(method, DECRYPT_MODE, keysize, bytes, password);
            
            return new String(output, safeCharset(charset));
        }
        catch(UnsupportedEncodingException e)
        {
            throw new RuntimeException(e);
        }
    }
    
    /**
     * 加/解密
     * 
     * @param method    ：加/解密方法（AES、DES）
     * @param mode        ：模式（加密/解密）
     * @param keysize    ：密匙长度
     * @param content    ：要加/解密的内容
     * @param password    ：密码
     * @return            ：加解密结果
     * @throws GeneralSecurityException    解密失败抛出异常
     */
    public final static byte[] crypt(String method, int mode, int keysize, byte[] content, String password)
    {
        try
        {
            KeyGenerator kgen    = KeyGenerator.getInstance(method);
            SecureRandom secure    = SecureRandom.getInstance(SEC_RAN_ALG);
            String seed            = GeneralHelper.safeString(password);
            
            secure.setSeed(seed.getBytes());
            kgen.init(keysize, secure);

            SecretKey secretKey    = kgen.generateKey();
            byte[] enCodeFormat    = secretKey.getEncoded();
            SecretKeySpec key    = new SecretKeySpec(enCodeFormat, method);
            Cipher cipher        = Cipher.getInstance(method);
            
            cipher.init(mode, key);
            return cipher.doFinal(content);
        }
        catch(Exception e)
        {
            throw new RuntimeException(e);
        }
    }
    
    private final static String safeCharset(String charset)
    {
        if(GeneralHelper.isStrEmpty(charset))
            charset = DEFAULT_ENCODING;
            
        return charset;
    }

    /**
     * 生成RSA密钥对
     *
     * @return KeyPair 密钥对
     */
    public final static KeyPair generateRSAKeyPair()
    {
        return generateRSAKeyPair(DEFAULT_RSA_KEY_SIZE);
    }
        
    /**
     * 生成RSA密钥对
     * 
     * @param keySize 密钥长度
     * @return KeyPair 密钥对
     */
    public final static KeyPair generateRSAKeyPair(int keySize)
    {
        try
        {
            KeyPairGenerator kpg = KeyPairGenerator.getInstance(RSA);
            kpg.initialize(keySize);
            return kpg.generateKeyPair();
        }
        catch(Exception e)
        {
            throw new RuntimeException(e);
        }
    }
        
    /**
     * 获取公钥字符串（Base64编码）
     * 
     * @param keyPair 密钥对
     * @return String 公钥字符串
     */
    public final static String getRSAPublicKey(KeyPair keyPair)
    {
        RSAPublicKey publicKey = (RSAPublicKey) keyPair.getPublic();
        return Base64.getEncoder().encodeToString(publicKey.getEncoded());
    }
        
    /**
     * 获取私钥字符串（Base64编码）
     * 
     * @param keyPair 密钥对
     * @return String 私钥字符串
     */
    public final static String getRSAPrivateKey(KeyPair keyPair)
    {
        RSAPrivateKey privateKey = (RSAPrivateKey) keyPair.getPrivate();
        return Base64.getEncoder().encodeToString(privateKey.getEncoded());
    }
        
    /**
     * RSA加密
     * 
     * @param content 待加密内容
     * @param publicKey 公钥字符串
     * @return String 加密后字符串
     */
    public final static String rsaEncrypt(String content, String publicKey)
    {
        return rsaEncrypt(content, publicKey, null);
    }
        
    /**
     * RSA加密
     * 
     * @param content 待加密内容
     * @param publicKey 公钥字符串
     * @param charset 字符编码
     * @return String 加密后字符串
     */
    public final static String rsaEncrypt(String content, String publicKey, String charset)
    {
        try
        {
            Cipher cipher = Cipher.getInstance(DEFAULT_RSA_CIPHER);
            cipher.init(Cipher.ENCRYPT_MODE, getPublicKey(publicKey));
            byte[] encryptedBytes = cipher.doFinal(content.getBytes(safeCharset(charset)));
            return Base64.getEncoder().encodeToString(encryptedBytes);
        }
        catch(Exception e)
        {
            throw new RuntimeException(e);
        }
    }
        
    /**
     * RSA解密
     * 
     * @param content 待解密内容
     * @param privateKey 私钥字符串
     * @return String 解密后字符串
     */
    public final static String rsaDecrypt(String content, String privateKey)
    {
        return rsaDecrypt(content, privateKey, null);
    }
        
    /**
     * RSA解密
     * 
     * @param content 待解密内容
     * @param privateKey 私钥字符串
     * @param charset 字符编码
     * @return String 解密后字符串
     */
    public final static String rsaDecrypt(String content, String privateKey, String charset)
    {
        try
        {
            Cipher cipher = Cipher.getInstance(DEFAULT_RSA_CIPHER);
            cipher.init(Cipher.DECRYPT_MODE, getPrivateKey(privateKey));
            byte[] decryptedBytes = cipher.doFinal(Base64.getDecoder().decode(content));
            return new String(decryptedBytes, safeCharset(charset));
        }
        catch(Exception e)
        {
            throw new RuntimeException(e);
        }
    }

    /**
     * 签名
     *
     * @param content 待签名内容
     * @param privateKey 私钥字符串
     * @return String 签名结果
     */
    public final static String rsaSign(String content, String privateKey)
    {
        return rsaSign(content, privateKey, DEFAULT_RSA_SIGN_ALGORITHM);
    }
        
    /**
     * 签名
     * 
     * @param content 待签名内容
     * @param privateKey 私钥字符串
     * @param algorithm 签名算法
     * @return String 签名结果
     */
    public final static String rsaSign(String content, String privateKey, String algorithm)
    {
        try
        {
            Signature signature = Signature.getInstance(algorithm);
            signature.initSign(getPrivateKey(privateKey));
            signature.update(content.getBytes(DEFAULT_ENCODING));
            return Base64.getEncoder().encodeToString(signature.sign());
        }
        catch(Exception e)
        {
            throw new RuntimeException(e);
        }
    }

    /**
     * 验签
     *
     * @param content 已签名内容
     * @param publicKey 公钥字符串
     * @param sign 签名值
     * @return boolean 验签结果
     */
    public final static boolean rsaVerify(String content, String publicKey, String sign)
    {
        return rsaVerify(content, publicKey, DEFAULT_RSA_SIGN_ALGORITHM, sign);
    }
        
    /**
     * 验签
     * 
     * @param content 已签名内容
     * @param publicKey 公钥字符串
     * @param algorithm 签名算法
     * @param sign 签名值
     * @return boolean 验签结果
     */
    public final static boolean rsaVerify(String content, String publicKey, String algorithm, String sign)
    {
        try
        {
            Signature signature = Signature.getInstance(algorithm);
            signature.initVerify(getPublicKey(publicKey));
            signature.update(content.getBytes(DEFAULT_ENCODING));
            return signature.verify(Base64.getDecoder().decode(sign));
        }
        catch(Exception e)
        {
            throw new RuntimeException(e);
        }
    }
        
    /**
     * 从Base64编码的公钥字符串获取PublicKey对象
     * 
     * @param publicKey 公钥字符串
     * @return PublicKey PublicKey对象
     */
    private final static PublicKey getPublicKey(String publicKey)
    {
        try
        {
            byte[] publicKeyBytes = Base64.getDecoder().decode(publicKey);
            X509EncodedKeySpec keySpec = new X509EncodedKeySpec(publicKeyBytes);
            KeyFactory keyFactory = KeyFactory.getInstance(RSA);
            return keyFactory.generatePublic(keySpec);
        }
        catch(Exception e)
        {
            throw new RuntimeException(e);
        }
    }
        
    /**
     * 从Base64编码的私钥字符串获取PrivateKey对象
     * 
     * @param privateKey 私钥字符串
     * @return PrivateKey PrivateKey对象
     */
    private final static PrivateKey getPrivateKey(String privateKey)
    {
        try
        {
            byte[] privateKeyBytes = Base64.getDecoder().decode(privateKey);
            PKCS8EncodedKeySpec keySpec = new PKCS8EncodedKeySpec(privateKeyBytes);
            KeyFactory keyFactory = KeyFactory.getInstance(RSA);
            return keyFactory.generatePrivate(keySpec);
        }
        catch(Exception e)
        {
            throw new RuntimeException(e);
        }
    }
    
    public static String mysqlAESEncrypt(String content, String password)
    {
        return mysqlAESEncrypt(content, password, DEFAULT_ENCODING);
    }
    
    public static final String mysqlAESEncrypt(String content, String password, String charset)
    {
        try
        {
            charset  = safeCharset(charset);
            password = GeneralHelper.safeString(password);
            
            SecretKeySpec key = genMySqlAESKey(password, charset);
            byte[] bytes = content.getBytes(charset);

            Cipher cipher = Cipher.getInstance(MYSQL_CIPHER);
            cipher.init(Cipher.ENCRYPT_MODE, key);

            return bytes2HexStr(cipher.doFinal(bytes));
        }
        catch(Exception e)
        {
            throw new RuntimeException(e);
        }
    }
    
    public static final String mysqlAESDecrypt(String content, String password)
    {
        return mysqlAESDecrypt(content, password, DEFAULT_ENCODING);
    }

    public static final String mysqlAESDecrypt(String content, String password, String charset)
    {
        try
        {
            charset  = safeCharset(charset);
            password = GeneralHelper.safeString(password);
                        
            SecretKeySpec key = genMySqlAESKey(password, charset);
            byte[] bytes = hexStr2Bytes(content);

            Cipher cipher = Cipher.getInstance(MYSQL_CIPHER);
            cipher.init(Cipher.DECRYPT_MODE, key);

            return new String(cipher.doFinal(bytes), charset);
        }
        catch(Exception e)
        {
            throw new RuntimeException(e);
        }
    }

    private static final SecretKeySpec genMySqlAESKey(final String key, final String charset)
    {
        try
        {
            final byte[] finalKey = new byte[16];
            byte[] bytes = key.getBytes(charset);

            for(int i = 0; i < bytes.length; i++)
                finalKey[i % 16] ^= bytes[i];

            return new SecretKeySpec(finalKey, AES);
        }
        catch(Exception e)
        {
            throw new RuntimeException(e);
        }
    }

    /**
     * 生成SM2密钥对。
     *
     * @return 密钥对（公钥和私钥）
     */
    public static final AsymmetricCipherKeyPair generateSM2KeyPair()
    {
        ECKeyPairGenerator generator = new ECKeyPairGenerator();
        generator.init(new ECKeyGenerationParameters(DOMAIN_PARAMS, new SecureRandom()));
        return generator.generateKeyPair();
    }

    /**
     * 使用SM2算法加密文本。
     *
     * @param input     待加密文本
     * @param publicKey 公钥
     * @return 加密后的数据
     */
    public static final String sm2EncryptString(String input, String publicKey)
    {
        return Hex.toHexString(sm2Encrypt(input, stringToSm2PublicKey(publicKey)));
    }

    /**
     * 使用SM2算法加密文本。
     *
     * @param input     文本数据
     * @param publicKey 公钥
     * @return 加密后的数据
     */
    public static final byte[] sm2Encrypt(String input, String publicKey)
    {
        return sm2Encrypt(input, stringToSm2PublicKey(publicKey));
    }

    /**
     * 使用SM2算法加密文本。
     *
     * @param input     文本数据
     * @param publicKey 公钥
     * @return 加密后的数据
     */
    public static final byte[] sm2Encrypt(String input, ECPublicKeyParameters publicKey)
    {
        try
        {
            SM2Engine engine = new SM2Engine();
            engine.init(true, new ParametersWithRandom(publicKey, new SecureRandom()));
            byte[] inputBytes = input.getBytes();
            return engine.processBlock(inputBytes, 0, inputBytes.length);
        }
        catch(Exception e)
        {
            throw new IllegalArgumentException("SM2 encrypt failed", e);
        }
    }

    /**
     * 使用SM2算法解密数据。
     *
     * @param encrypted  加密的数据
     * @param privateKey 私钥
     * @return 解密后的文本
     */
    public static final String sm2Decrypt(String encrypted, String privateKey)
    {
        return sm2Decrypt(Hex.decode(encrypted), privateKey);
    }

    /**
     * 使用SM2算法解密数据。
     *
     * @param encrypted  加密的数据
     * @param privateKey 私钥
     * @return 解密后的文本
     */
    public static final String sm2Decrypt(byte[] encrypted, String privateKey)
    {
        return sm2Decrypt(encrypted, stringToSm2PrivateKey(privateKey));
    }

    /**
     * 使用SM2算法解密数据。
     *
     * @param encrypted  加密的数据
     * @param privateKey 私钥
     * @return 解密后的文本
     */
    public static final String sm2Decrypt(byte[] encrypted, ECPrivateKeyParameters privateKey)
    {
        if(encrypted == null || encrypted.length == 0)
            throw new IllegalArgumentException("encrypted content is empty");

        if(encrypted[0] != SM2_ENC_CONTENT_PREFIX)
        {
            byte[] origin = encrypted;
            encrypted     = new byte[encrypted.length + 1];
            encrypted[0]  = SM2_ENC_CONTENT_PREFIX;
            System.arraycopy(origin, 0, encrypted, 1, origin.length);
        }

        try
        {
            SM2Engine engine = new SM2Engine();
            engine.init(false, privateKey);
            byte[] decryptedBytes = engine.processBlock(encrypted, 0, encrypted.length);
            return new String(decryptedBytes);
        }
        catch(Exception e)
        {
            throw new IllegalArgumentException("SM2 decrypt failed", e);
        }
    }

    /**
     * 使用SM2算法进行数据签名。
     *
     * @param input      需要签名的数据
     * @param privateKey 私钥
     * @return 签名
     */
    public static final String sm2SignString(String input, String privateKey)
    {
        return Hex.toHexString(sm2Sign(input, privateKey));
    }

    /**
     * 使用SM2算法进行数据签名。
     *
     * @param input      需要签名的数据
     * @param privateKey 私钥
     * @return 签名
     */
    public static final byte[] sm2Sign(String input, String privateKey)
    {
        return sm2Sign(input, stringToSm2PrivateKey(privateKey));
    }

    /**
     * 使用SM2算法进行数据签名。
     *
     * @param input      需要签名的数据
     * @param privateKey 私钥
     * @return 签名
     */
    public static final byte[] sm2Sign(String input, ECPrivateKeyParameters privateKey)
    {
        try
        {
            SM2Signer signer = new SM2Signer();
            signer.init(true, new ParametersWithRandom(privateKey, new SecureRandom()));
            byte[] inputBytes = input.getBytes();
            signer.update(inputBytes, 0, inputBytes.length);
            return signer.generateSignature();
        }
        catch(Exception e)
        {
            throw new IllegalArgumentException("SM2 sign failed", e);
        }
    }

    /**
     * 使用SM2算法验证签名。
     *
     * @param input     数据
     * @param signature 签名
     * @param publicKey 公钥
     * @return 是否验证成功
     */
    public static final boolean sm2Verify(String input, String signature, String publicKey)
        {
            return sm2Verify(input, Hex.decode(signature), publicKey);
        }

    /**
     * 使用SM2算法验证签名。
     *
     * @param input     数据
     * @param signature 签名
     * @param publicKey 公钥
     * @return 是否验证成功
     */
    public static final boolean sm2Verify(String input, byte[] signature, String publicKey)
    {
        return sm2Verify(input, signature, stringToSm2PublicKey(publicKey));
    }

    /**
     * 使用SM2算法验证签名。
     *
     * @param input     数据
     * @param signature 签名
     * @param publicKey 公钥
     * @return 是否验证成功
     */
    public static final boolean sm2Verify(String input, byte[] signature, ECPublicKeyParameters publicKey)
    {
        try
        {
            SM2Signer signer = new SM2Signer();
            signer.init(false, publicKey);
            byte[] inputBytes = input.getBytes();
            signer.update(inputBytes, 0, inputBytes.length);
            return signer.verifySignature(signature);
        }
        catch(Exception e)
        {
            return false;
        }
    }

    /**
     * 获取公钥字符串。
     *
     * @param keyPair 密钥对
     * @return 公钥字符串
     */
    public static final String getSm2PublicKeyString(AsymmetricCipherKeyPair keyPair)
    {
        ECPublicKeyParameters ecPublicKeyParameters = (ECPublicKeyParameters) keyPair.getPublic();
        return Hex.toHexString(ecPublicKeyParameters.getQ().getEncoded(false));
    }

    /**
     * 获取私钥字符串。
     *
     * @param keyPair 密钥对
     * @return 私钥字符串
     */
    public static final String getSm2PrivateKeyString(AsymmetricCipherKeyPair keyPair)
    {
        ECPrivateKeyParameters ecPrivateKeyParameters = (ECPrivateKeyParameters) keyPair.getPrivate();
        return Hex.toHexString(ecPrivateKeyParameters.getD().toByteArray());
    }

    /**
     * 从字符串恢复公钥。
     *
     * @param data 公钥字符串
     * @return 公钥
     */
    public static final ECPublicKeyParameters stringToSm2PublicKey(String data)
    {
        return new ECPublicKeyParameters(DOMAIN_PARAMS.getCurve().decodePoint(Hex.decode(data)), DOMAIN_PARAMS);
    }

    /**
     * 从字符串恢复私钥。
     *
     * @param data 私钥字符串
     * @return 私钥
     */
    public static final ECPrivateKeyParameters stringToSm2PrivateKey(String data)
    {
        return new ECPrivateKeyParameters(new BigInteger(Hex.decode(data)), DOMAIN_PARAMS);
    }

}
