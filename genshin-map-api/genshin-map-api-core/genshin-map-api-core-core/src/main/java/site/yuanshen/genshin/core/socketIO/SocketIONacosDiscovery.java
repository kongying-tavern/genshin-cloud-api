package site.yuanshen.genshin.core.socketIO;

import com.alibaba.cloud.nacos.NacosDiscoveryProperties;
import com.alibaba.cloud.nacos.NacosServiceManager;
import com.alibaba.nacos.api.exception.NacosException;
import com.alibaba.nacos.api.naming.pojo.Instance;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.context.SmartLifecycle;
import org.springframework.context.annotation.Configuration;

@Configuration
@AutoConfigureAfter({ SocketIOConfiguration.class })
@Slf4j
@RequiredArgsConstructor
public class SocketIONacosDiscovery implements SmartLifecycle {
    private final SocketIOProperties properties;

    private final NacosDiscoveryProperties discoveryProperties;

    private final NacosServiceManager nacosServiceManager;

    private static final String WEBSOCKET_SERVICE_NAME = "api-ws";

    /**
     * 高于 api-core 自动注册使用的 phase（0）。关闭时先注销 api-ws，Spring 随后才停 api-core、
     * 关闭两者共用的 NamingService；反过来会让注销落到已关闭的连接上。
     */
    private static final int PHASE = 100;

    private volatile boolean running = false;

    @Override
    public void start() {
        Instance instance = new Instance();
        instance.setIp(discoveryProperties.getIp());
        instance.setPort(properties.getPort());
        instance.setHealthy(true);
        instance.getMetadata().put("preserved.register.source", "SPRING_CLOUD");
        instance.getMetadata().put("protocol", "netty.socket");
        try {
            nacosServiceManager.getNamingService().registerInstance(WEBSOCKET_SERVICE_NAME, instance);
            running = true;
            log.info("注册 {} 实例 {}:{} 完成", WEBSOCKET_SERVICE_NAME, instance.getIp(), instance.getPort());
        } catch (NacosException e) {
            throw new IllegalStateException("注册 " + WEBSOCKET_SERVICE_NAME + " 实例失败", e);
        }
    }

    @Override
    public void stop() {
        try {
            nacosServiceManager.getNamingService()
                .deregisterInstance(WEBSOCKET_SERVICE_NAME, discoveryProperties.getIp(), properties.getPort());
            log.info("注销 {} 实例完成", WEBSOCKET_SERVICE_NAME);
        } catch (NacosException e) {
            log.warn("注销 " + WEBSOCKET_SERVICE_NAME + " 实例失败", e);
        } finally {
            running = false;
        }
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    @Override
    public int getPhase() {
        return PHASE;
    }
}
