package org.example.gray.graydemo;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("org.example.gray.graydemo.mapper")
public class GrayDemoApplication {

    public static void main(String[] args) {
        SpringApplication.run(GrayDemoApplication.class, args);
    }

}
