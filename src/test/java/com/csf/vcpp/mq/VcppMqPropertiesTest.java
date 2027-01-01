package com.csf.vcpp.mq;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VcppMqPropertiesTest {

	@Test
	void defaultsToRabbit() {
		VcppMqProperties props = new VcppMqProperties();
		props.afterPropertiesSet();
		assertEquals("rabbit", props.getType());
		assertTrue(props.isRabbit());
		assertFalse(props.isMqtt());
	}

	@Test
	void rejectsUnknownType() {
		VcppMqProperties props = new VcppMqProperties();
		props.setType("kafka");
		assertThrows(IllegalArgumentException.class, props::afterPropertiesSet);
	}

	@Test
	void mqttRequiresUrl() {
		VcppMqProperties props = new VcppMqProperties();
		props.setType("mqtt");
		props.getMqtt().setUrl("");
		assertThrows(IllegalArgumentException.class, props::afterPropertiesSet);
	}

	@Test
	void acceptsValidMqtt() {
		VcppMqProperties props = new VcppMqProperties();
		props.setType("mqtt");
		props.getMqtt().setUrl("tcp://127.0.0.1:1883");
		assertDoesNotThrow(props::afterPropertiesSet);
		assertTrue(props.isMqtt());
	}
}
