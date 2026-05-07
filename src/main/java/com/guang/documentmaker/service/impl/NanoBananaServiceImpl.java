package com.guang.documentmaker.service.impl;

import com.google.genai.Client;
import com.google.genai.types.GenerateContentConfig;
import com.google.genai.types.GenerateContentResponse;
import com.google.genai.types.ImageConfig;
import com.google.genai.types.Part;
import com.guang.documentmaker.config.NanoBananaConfig;
import com.guang.documentmaker.model.dto.image.ImageData;
import com.guang.documentmaker.model.dto.image.ImageRequest;
import com.guang.documentmaker.model.enmus.ImageMethodEnum;
import com.guang.documentmaker.service.ImageSearchService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import static com.guang.documentmaker.constant.ArticleConstant.PICSUM_URL_TEMPLATE;

/**
 * @Author L.
 * @Date 2026/5/7 12:31
 * @Description TODO
 * @Version 1.0
 */
@Slf4j
@Service
public class NanoBananaServiceImpl implements ImageSearchService {
    @Resource
    private NanoBananaConfig nanoBananaConfig;

    @Override
    public String getImage(ImageRequest request) {
        return null;
    }

    @Override
    public ImageData getImageData(ImageRequest request) {
        String prompt = request.getEffectiveParam(true);
        return generateImageData(prompt);
    }

    /**
     * 根据prompt生成图片
     * @param prompt 提示词
     * @return ImageData
     */
    private ImageData generateImageData(String prompt) {
        try {
            // 使用 Builder 显式设置 API Key
            Client genaiClient = Client.builder()
                    .apiKey(nanoBananaConfig.getApiKey())
                    .build();

            try {
                // 构建图片配置
                ImageConfig.Builder imageConfigBuilder = ImageConfig.builder()
                        .aspectRatio(nanoBananaConfig.getAspectRatio());

                // Gemini 3 Pro Image 支持更高分辨率
                String model = nanoBananaConfig.getModel();
                if (model != null && model.contains("gemini-3-pro")) {
                    imageConfigBuilder.imageSize(nanoBananaConfig.getImageSize());
                }

                // 构建生成配置
                GenerateContentConfig config = GenerateContentConfig.builder()
                        .responseModalities("TEXT", "IMAGE")
                        .imageConfig(imageConfigBuilder.build())
                        .build();

                log.info("Nano Banana 开始生成图片, model={}, prompt={}", model, prompt);

                // 调用 Gemini API 生成图片
                GenerateContentResponse response = genaiClient.models.generateContent(
                        model != null ? model : "gemini-2.5-flash-image",
                        prompt,
                        config);

                // 从响应中提取图片数据
                if (response.parts() != null) {
                    for (Part part : response.parts()) {
                        if (part.inlineData().isPresent()) {
                            var blob = part.inlineData().get();
                            if (blob.data().isPresent()) {
                                byte[] imageBytes = blob.data().get();
                                String mimeType = blob.mimeType().orElse("image/png");

                                log.info("Nano Banana 图片生成成功, size={} bytes, mimeType={}",
                                        imageBytes.length, mimeType);

                                return ImageData.fromBytes(imageBytes, mimeType);
                            }
                        }
                    }
                }

                log.warn("Nano Banana 未生成图片, prompt={}", prompt);
                return null;

            } finally {
                genaiClient.close();
            }
        } catch (Exception e) {
            log.error("Nano Banana 生成图片异常, prompt={}", prompt, e);
            return null;
        }
    }

    @Override
    public String searchImage(String keywords) {
        return "";
    }

    @Override
    public ImageMethodEnum getMethod() {
        return ImageMethodEnum.NANO_BANANA;
    }

    @Override
    public String getFallbackImage(int position) {
        return String.format(PICSUM_URL_TEMPLATE, position);
    }

    @Override
    public boolean isAvailable() {
        return false;
    }
}
