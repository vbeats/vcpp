package com.csf.vcpp.ykc;

import com.csf.vcpp.ykc.enums.FrameType;
import com.csf.vcpp.ykc.enums.YkcVersion;
import com.csf.vcpp.ykc.utils.YkcAckUtil;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 应答帧组包冒烟测试。
 */
class YkcUpLinkSmokeTest {

	@Test
	void ackSequenceBytesEchoRequestBytesInLittleEndian() {
		// 上行用小端解析序列号；应答必须按相同字节序回写，即与请求 wire 字节完全一致。
		// 选两字节不同的值，确保能区分大端/小端（0x1234 小端=34 12，大端=12 34）。
		int sequence = 0x1234;
		ByteBuf body = Unpooled.buffer(1).writeByte(0x00);
		ByteBuf ack = YkcAckUtil.createAck(YkcVersion.V15, sequence, (byte) 0x00, FrameType.HEARTBEAT_ACK, body);

		try {
			assertEquals((byte) 0x34, ack.getByte(2), "应答序列号低字节应等于请求低字节 0x34");
			assertEquals((byte) 0x12, ack.getByte(3), "应答序列号高字节应等于请求高字节 0x12");
		} finally {
			ack.release();
		}
	}
}
