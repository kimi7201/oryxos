package com.oryxos;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * OryxOS 启动入口（骨架版本）。
 *
 * <p>目前仅验证多模块装配与 fat JAR 打包；
 * Picocli 子命令分发（oryxos init/chat/serve/...）在 US-1/US-2 实施时接入。
 */
@SpringBootApplication(scanBasePackages = "com.oryxos")
public class OryxOsApplication {

    public static void main(String[] args) {
        SpringApplication.run(OryxOsApplication.class, args);
    }
}
