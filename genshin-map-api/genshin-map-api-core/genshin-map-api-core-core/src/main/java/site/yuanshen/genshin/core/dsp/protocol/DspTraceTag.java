package site.yuanshen.genshin.core.dsp.protocol;

/**
 * DSP 追踪标签的计算。
 *
 * <p>标签是 {@code HMAC-SHA256(签名密钥, "dsp-trace:v1:" + uid)} 的前 8 字节，即 16 位小写 hex，
 * 与边缘验签侧的 trace_tag() 使用同一算法。uid 以十进制字符串参与 HMAC。
 *
 * <p>域分隔前缀让标签不会与任何一段 DSP 签名撞上，带版本号是为了将来换算法时新旧标签可区分。
 * 持签名密钥的一方枚举 uid 重算即可反查，其他人只能判断两张图是不是同一个人。
 *
 * <p>无状态工具类，只服务于签发日志，不进 Cookie 和 payload，不改变 DSP 协议。
 */
public final class DspTraceTag {

    private static final String TRACE_PREFIX = "dsp-trace:v1:";

    private static final int TAG_HEX_LEN = 16;

    private DspTraceTag() {
    }

    /**
     * @param secretKey DSP 签名密钥
     * @param uid       用户标识，取自 JWT 的 userId
     * @return 16 位小写 hex 的追踪标签
     */
    public static String of(String secretKey, long uid) {
        return DspSigner.sign(secretKey, TRACE_PREFIX + uid).substring(0, TAG_HEX_LEN);
    }
}
