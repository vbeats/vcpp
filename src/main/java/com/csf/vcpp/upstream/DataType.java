package com.csf.vcpp.upstream;

import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * MQ 上行数据类型，按需逐个补充枚举值。
 */
@Getter
@AllArgsConstructor
public enum DataType {

	;

	@JsonValue
	private final String type;
	private final String desc;
}
