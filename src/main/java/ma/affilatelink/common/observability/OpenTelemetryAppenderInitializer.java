package ma.affilatelink.common.observability;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.instrumentation.logback.appender.v1_0.OpenTelemetryAppender;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class OpenTelemetryAppenderInitializer implements InitializingBean {

    private final ObjectProvider<OpenTelemetry> openTelemetry;

    @Override
    public void afterPropertiesSet() {
        openTelemetry.ifAvailable(OpenTelemetryAppender::install);
    }
}
