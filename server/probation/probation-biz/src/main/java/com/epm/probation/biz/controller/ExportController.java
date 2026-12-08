package com.epm.probation.biz.controller;

import com.epm.common.core.http.R;
import com.epm.common.security.annotation.PreAuthorize;
import com.epm.probation.api.vo.ExportTaskVO;
import com.epm.probation.biz.adapter.IExportStorage;
import com.epm.probation.biz.service.IExportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AllArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Date;

/**
 * 管理端 - 导出任务
 */
@RestController
@AllArgsConstructor
@RequestMapping("/admin/v1/probation/exports")
@Tag(name = "管理端-导出任务", description = "任务进度与文件下载")
public class ExportController {

    private final IExportService exportService;

    private final IExportStorage storage;

    @GetMapping("/{taskNo}")
    @PreAuthorize("probation:export")
    @Operation(summary = "导出任务进度")
    public R<ExportTaskVO> detail(@PathVariable("taskNo") String taskNo) {
        ExportTaskVO task = exportService.detail(taskNo);
        return task == null ? R.fail("导出任务不存在") : R.data(task);
    }

    @GetMapping("/{taskNo}/download")
    @PreAuthorize("probation:export")
    @Operation(summary = "下载导出文件", description = "文件过期返回错误码60002")
    public ResponseEntity<?> download(@PathVariable("taskNo") String taskNo) throws IOException {
        ExportTaskVO task = exportService.detail(taskNo);
        if (task == null || task.getStatus() != 2) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(R.fail("导出文件尚未生成"));
        }
        if (task.getExpireTime() != null && task.getExpireTime().before(new Date())) {
            return ResponseEntity.status(HttpStatus.GONE).body(R.fail(60002, "导出文件已过期"));
        }
        Path path = storage.resolve(taskNo);
        if (path == null) {
            return ResponseEntity.status(HttpStatus.GONE).body(R.fail(60002, "导出文件已过期或被清理"));
        }
        ByteArrayResource resource = new ByteArrayResource(Files.readAllBytes(path));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + task.getFileName())
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .body(resource);
    }
}
