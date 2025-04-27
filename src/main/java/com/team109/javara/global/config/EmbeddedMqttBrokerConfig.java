package com.team109.javara.global.config; // 실제 패키지 경로 확인

import io.moquette.broker.Server;
import io.moquette.broker.config.IConfig;
import io.moquette.broker.config.MemoryConfig; // MemoryConfig 사용

import io.moquette.interception.InterceptHandler; // InterceptHandler 임포트

import jakarta.annotation.PreDestroy; // jakarta 패키지 사용 확인
import lombok.extern.slf4j.Slf4j; // Lombok @Slf4j 사용 확인

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource; // Spring의 Resource 사용

import java.io.IOException;
import java.io.InputStream; // InputStream 임포트
import java.util.Collections;
import java.util.List;
import java.util.Properties; // Properties 임포트
// import java.util.concurrent.Executors; // 필요한 경우 Executor 설정

@Slf4j // Lombok 로거
@Configuration
public class EmbeddedMqttBrokerConfig {

    // 설정 파일 경로를 application.properties 등에서 주입받음
    @Value("classpath:moquette.conf") // src/main/resources/moquette.conf 참조
    private Resource moquetteConfigResource;

    private Server mqttBroker; // Moquette 서버 객체

    // Moquette 서버 Bean 생성
    // destroyMethod를 명시하여 Spring이 컨텍스트 종료 시 stopServer() 호출하도록 함
    @Bean(destroyMethod = "stopServer")
    public Server mqttBrokerServer() throws IOException {
        log.info("Initializing embedded Moquette MQTT broker...");

        IConfig config = null;
        try (InputStream is = moquetteConfigResource.getInputStream()) {
            // Spring Resource에서 InputStream을 얻어 Java Properties 객체로 로드
            Properties properties = new Properties();
            properties.load(is);

            // Moquette의 MemoryConfig를 사용하여 Properties 객체로부터 설정 로드
            config = new MemoryConfig(properties);

        } catch (IOException e) {
            log.error("Failed to load Moquette config resource: {}", moquetteConfigResource, e);
            throw new RuntimeException("Failed to load Moquette config", e);
        }

        // 설정 로딩 확인 (디버깅용)
        log.info("Moquette config loaded. Port: {}, Host: {}",
                config.getProperty("port", "1883"),
                config.getProperty("host", "0.0.0.0"));

        mqttBroker = new Server();

        // --- 브로커 시작 ---
        // startServer 메소드는 여러 오버로드가 있습니다.
        // IConfig config, List<? extends InterceptHandler> userHandlers 인자를 받는 메소드 사용
        List<? extends InterceptHandler> userHandlers = Collections.emptyList(); // 필요시 커스텀 핸들러 추가

        // 가장 기본적인 startServer 오버로드 사용 (config, userHandlers)
        mqttBroker.startServer(config, userHandlers);
        // --- 브로커 시작 완료 ---


        log.info("Embedded Moquette MQTT broker started successfully!");
        log.info("Broker is listening on host: {} port: {}",
                config.getProperty("host", "0.0.0.0"),
                config.getProperty("port", "1883"));
        // 웹소켓 포트 로깅 (설정에 있을 경우)
        String wsPort = config.getProperty("websocket_port");
        if (wsPort != null && !wsPort.isEmpty()) {
            log.info("Broker WebSocket is listening on port: {}", wsPort);
        }

        // JVM 종료 시 브로커가 정상적으로 종료되도록 Hook 추가 (안전 장치)
        // @PreDestroy가 Spring의 관리 방식이지만, 이것도 나쁘지 않습니다.
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            if (mqttBroker != null) { // isServerUp() 제거
                log.info("Shutting down embedded Moquette MQTT broker from JVM hook...");
                try {
                    mqttBroker.stopServer();
                    log.info("Embedded Moquette MQTT broker stopped from JVM hook.");
                } catch (Exception e) {
                    log.error("Error stopping Moquette broker from JVM hook", e);
                }
            } else {
                log.info("Embedded Moquette MQTT broker not initialized.");
            }
        }));

        return mqttBroker;
    }

    // Spring 컨텍스트 종료 시 브로커 종료 (JVM Hook과 중복될 수 있으나 Spring 관리 방식)
    // @Bean(destroyMethod)를 사용하는 경우, 여기서 다시 stopServer()를 호출하면 이미 종료되었을 수 있습니다.
    // isServerUp() 등으로 상태를 확인하거나, 둘 중 하나만 사용하세요.
    @PreDestroy
    public void stopBrokerPreDestroy() { // 메소드 이름 변경하여 혼동 방지
        if (mqttBroker != null) { // isServerUp() 제거
            log.info("Stopping embedded Moquette MQTT broker via @PreDestroy...");
            try {
                mqttBroker.stopServer();
                log.info("Embedded Moquette MQTT broker stopped via @PreDestroy.");
            } catch (Exception e) {
                log.error("Error stopping Moquette broker via @PreDestroy", e);
            }
        } else {
            log.info("Embedded Moquette MQTT broker not initialized.");
        }
    }
}