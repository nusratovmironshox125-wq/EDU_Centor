package uz.educentor.media.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import uz.educentor.media.domain.ExternalVideoLink;
import uz.educentor.media.domain.UploadPolicy;
import uz.educentor.media.domain.WatchProgress;

/**
 * Domain rules built from {@link MediaProperties}.
 */
@Configuration(proxyBeanMethods = false)
public class MediaConfig {

    public static final String MATERIAL_POLICY = "materialUploadPolicy";
    public static final String VIDEO_POLICY = "videoUploadPolicy";

    @Bean(MATERIAL_POLICY)
    UploadPolicy materialUploadPolicy(MediaProperties properties) {
        return new UploadPolicy("Material", properties.maxMaterialSize().toBytes(),
                properties.materialContentTypes());
    }

    @Bean(VIDEO_POLICY)
    UploadPolicy videoUploadPolicy(MediaProperties properties) {
        return new UploadPolicy("Video", properties.maxVideoSize().toBytes(), properties.videoContentTypes());
    }

    @Bean
    ExternalVideoLink externalVideoLink(MediaProperties properties) {
        return new ExternalVideoLink(properties.externalVideoHosts());
    }

    @Bean
    WatchProgress watchProgress(MediaProperties properties) {
        return new WatchProgress(properties.completionPercent());
    }
}
