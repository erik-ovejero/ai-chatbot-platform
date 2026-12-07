package com.aichatbot.platform;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

import com.aichatbot.platform.config.BusinessProfiles;

@SpringBootApplication
@EnableConfigurationProperties(BusinessProfiles.class)
public class AiChatbotPlatformApplication {

	public static void main(String[] args) {
		SpringApplication.run(AiChatbotPlatformApplication.class, args);
	}

}
