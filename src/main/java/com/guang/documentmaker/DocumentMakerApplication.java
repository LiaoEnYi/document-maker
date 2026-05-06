package com.guang.documentmaker;

import jdk.jfr.Enabled;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

/**
 * @author Ocean
 */
@SpringBootApplication
@MapperScan("com.guang.documentmaker.mapper")
@EnableAspectJAutoProxy(exposeProxy = true)
public class DocumentMakerApplication {

    public static void main(String[] args) {
        SpringApplication.run(DocumentMakerApplication.class, args);
    }

}
