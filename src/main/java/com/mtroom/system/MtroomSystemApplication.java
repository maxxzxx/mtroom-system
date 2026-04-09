package com.mtroom.system;

import com.mtroom.system.config.UploadProperties;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@MapperScan("com.mtroom.system.**.mapper")
@SpringBootApplication
@EnableConfigurationProperties(UploadProperties.class)
public class MtroomSystemApplication {

    public static void main(String[] args) {
        SpringApplication.run(MtroomSystemApplication.class, args);
    }
}
