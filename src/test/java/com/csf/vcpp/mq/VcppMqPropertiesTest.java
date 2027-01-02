package com.csf.vcpp.mq;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VcppMqPropertiesTest {

	@Test
	void defaultsToNone() {
		VcppMqProperties props = new VcppMqProperties();
		props.afterPropertiesSet();
		assertEquals("none", props.getType());
		assertTrue(props.isNone());
		assertFalse(props.isRabbit());
		assertFalse(props.isMqtt());
	}

	@Test
	void acceptsNoneRabbitAndMqtt() {
		VcppMqProperties props = new VcppMqProperties();
		props.setType("none");
		assertDoesNotThrow(props::afterPropertiesSet);
		assertTrue(props.isNone());

		props.setType("rabbit");
		assertDoesNotThrow(props::afterPropertiesSet);
		assertTrue(props.isRabbit());

		props.setType("mqtt");
		props.getMqtt().setUrl("tcp://127.0.0.1:1883");
		assertDoesNotThrow(props::afterPropertiesSet);
		assertTrue(props.isMqtt());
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
