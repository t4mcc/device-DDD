package org.dxy.trigger.http;

import lombok.RequiredArgsConstructor;
import org.dxy.cases.logicaldisc.FileStatusQueryService;
import org.dxy.type.vo.FileStatusVO;
import org.dxy.type.vo.R;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 文件归档状态只读查询接口。
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/files")
public class FileStatusQueryController {

    private final FileStatusQueryService queryService;

    @GetMapping("/{fileId}")
    public R<FileStatusVO> detail(@PathVariable Long fileId) {
        FileStatusVO vo = queryService.getById(fileId);
        return vo == null ? R.fail("文件不存在: " + fileId) : R.ok(vo);
    }
}
