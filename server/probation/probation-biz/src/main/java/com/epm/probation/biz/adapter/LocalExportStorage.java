package com.epm.probation.biz.adapter;

import com.epm.probation.biz.config.ExportProperties;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 本地导出文件存储
 */
@AllArgsConstructor
@Component
public class LocalExportStorage implements IExportStorage {

    private final ExportProperties properties;

    @Override
    public String save(String taskNo, byte[] content) {
        try {
            Files.createDirectories(Path.of(properties.getDir()));
            Files.write(file(taskNo), content);
        } catch (IOException ex) {
            throw new IllegalStateException("导出文件写入失败", ex);
        }
        return "/admin/v1/probation/exports/" + taskNo + "/download";
    }

    @Override
    public Path resolve(String taskNo) {
        Path path = file(taskNo);
        return Files.exists(path) ? path : null;
    }

    @Override
    public void delete(String taskNo) {
        try {
            Files.deleteIfExists(file(taskNo));
        } catch (IOException ignored) {
            // 清理失败不影响任务状态，目录巡检会再试
        }
    }

    private Path file(String taskNo) {
        return Path.of(properties.getDir(), taskNo + ".csv");
    }
}
