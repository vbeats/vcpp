package com.csf.vcpp.http;

import com.csf.vcpp.model.R;
import com.dtflys.forest.annotation.Address;
import com.dtflys.forest.annotation.ForestClient;
import com.dtflys.forest.annotation.JSONBody;
import com.dtflys.forest.annotation.Post;

import java.util.Map;

@ForestClient
@Address(basePath = "#{vcpp.api}")
public interface ApiClient {

	@Post(url = "/vcpp/device/login", readTimeout = 5000)
	R login(@JSONBody Map<String, Object> params);  // 设备登录验证

}
