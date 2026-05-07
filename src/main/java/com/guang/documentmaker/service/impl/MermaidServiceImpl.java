package com.guang.documentmaker.service.impl;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.io.IORuntimeException;
import cn.hutool.core.util.RuntimeUtil;
import cn.hutool.system.SystemUtil;
import com.guang.documentmaker.config.MermaidConfig;
import com.guang.documentmaker.model.dto.image.ImageData;
import com.guang.documentmaker.model.dto.image.ImageRequest;
import com.guang.documentmaker.model.enmus.ImageMethodEnum;
import com.guang.documentmaker.service.ImageSearchService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.File;

import static com.guang.documentmaker.constant.ArticleConstant.PICSUM_URL_TEMPLATE;

/**
 * @Author L.
 * @Date 2026/5/7 12:55
 * @Description TODO
 * @Version 1.0
 */
@Slf4j
@Service
public class MermaidServiceImpl implements ImageSearchService {
    @Resource
    private MermaidConfig mermaidConfig;

    @Deprecated
    @Override
    public String getImage(ImageRequest request) {
        return null;
    }

    @Deprecated
    @Override
    public String searchImage(String keywords) {
        return null;
    }

    @Override
    public ImageData getImageData(ImageRequest request) {
        String mermaidCode = request.getEffectiveParam(true);
        return generateDiagramData(mermaidCode);
    }

    private ImageData generateDiagramData(String mermaidCode) {
        if (mermaidCode == null || mermaidCode.trim().isEmpty()) {
            log.warn("Mermaid 代码为空");
            return null;
        }
        File tempInputFile = null;
        File tempOutputFile = null;
        try {
            tempInputFile = FileUtil.createTempFile("mermaid_input_", ".mmd", true);
            FileUtil.writeUtf8String(mermaidCode, tempInputFile);
            String outputExtension = "." + mermaidConfig.getOutputFormat();
            tempOutputFile = FileUtil.createTempFile("mermaid_output_", outputExtension, true);
            covertMermaidToImage(tempInputFile, tempOutputFile);
            // 检查输出文件
            if (!tempOutputFile.exists() || tempOutputFile.length() == 0) {
                log.error("Mermaid CLI 执行失败，输出文件不存在或为空");
                return null;
            }
            // 读取图片字节数据
            byte[] imageBytes = FileUtil.readBytes(tempOutputFile);
            String mimeType = getMimeType(mermaidConfig.getOutputFormat());

            log.info("Mermaid 图表生成成功, size={} bytes", imageBytes.length);
            return ImageData.fromBytes(imageBytes, mimeType);
        } catch (IORuntimeException e) {
            throw new RuntimeException(e);
        } finally {
            // 清理临时文件
            if (tempInputFile != null) {
                FileUtil.del(tempInputFile);
            }
            if (tempOutputFile != null) {
                FileUtil.del(tempOutputFile);
            }
        }

    }
    /**
     * 根据输出格式获取 MIME 类型
     */
    private String getMimeType(String format) {
        return switch (format.toLowerCase()) {
            case "png" -> "image/png";
            case "svg" -> "image/svg+xml";
            case "pdf" -> "application/pdf";
            default -> "image/png";
        };
    }
    private void covertMermaidToImage(File inputFile, File outputFile) {
        try {

            String command = SystemUtil.getOsInfo().isWindows() ? "mmdc.cmd" : mermaidConfig.getCliCommand();
            String cmdLine = String.format("%s -i %s -o %s -b %s",
                    command,
                    inputFile,
                    outputFile,
                    mermaidConfig.getBackgroundColor());
            if(mermaidConfig.getWidth() != null && mermaidConfig.getWidth() > 0) {
                cmdLine += "-w" + mermaidConfig.getWidth();
            }
            log.info("execute Mermaid cli command: {}",cmdLine);
            String result = RuntimeUtil.execForStr(cmdLine);
            log.debug("Mermaid CLI 执行结果: {}", result);
        } catch (Exception e) {
            log.error("执行 Mermaid CLI 失败", e);
            throw new RuntimeException("Mermaid CLI 执行失败: " + e.getMessage(), e);
        }
    }

    @Override
    public ImageMethodEnum getMethod() {
        return  ImageMethodEnum.MERMAID;
    }

    @Override
    public String getFallbackImage(int position) {
        return String.format(PICSUM_URL_TEMPLATE, position);
    }

    @Override
    public boolean isAvailable() {
        try {
            // 检查 mermaid-cli 是否已安装
            String command = SystemUtil.getOsInfo().isWindows() ? "mmdc.cmd" : mermaidConfig.getCliCommand();
            String checkCmd = command + " --version";
            String version = RuntimeUtil.execForStr(checkCmd);
            log.info("Mermaid CLI 版本: {}", version);
            return version != null && !version.isEmpty();
        } catch (Exception e) {
            log.warn("Mermaid CLI 不可用: {}", e.getMessage());
            return false;
        }
    }
}
