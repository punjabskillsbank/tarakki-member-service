package com.tarakki.member;

import com.tarakki.common.config.CorsConfig;
import com.tarakki.common.config.MapperConfig;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Import;

@SpringBootApplication(scanBasePackages = {"com.tarakki.member"})
@EntityScan(basePackages = {"com.tarakki.member.entity", "com.tarakki.common.entity"})
@Import({CorsConfig.class, MapperConfig.class})
public class TarakkiMemberServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(TarakkiMemberServiceApplication.class, args);
	}

}
