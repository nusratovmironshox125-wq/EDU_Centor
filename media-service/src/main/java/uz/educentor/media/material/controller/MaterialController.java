package uz.educentor.media.material.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import uz.educentor.common.api.ResponseFactory;
import uz.educentor.media.material.dto.MaterialFile;
import uz.educentor.media.material.dto.MaterialResponse;
import uz.educentor.media.material.service.MaterialService;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@Tag(name = "Materials")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class MaterialController {

    private final MaterialService materials;
    private final ResponseFactory responses;

    @Operation(summary = "Upload a lesson material (multipart: file, title, lessonId). Up to 50 MB")
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Created"),
            @ApiResponse(responseCode = "400", description = "Too large or file type not allowed"),
            @ApiResponse(responseCode = "403", description = "Not your group")})
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @PostMapping(path = "/groups/{groupId}/materials", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public uz.educentor.common.api.ApiResponse<MaterialResponse> upload(
            @PathVariable UUID groupId,
            @RequestPart("file") MultipartFile file,
            @RequestParam(name = "title", required = false) String title,
            @RequestParam(name = "lessonId", required = false) UUID lessonId) {
        return responses.ok(materials.upload(groupId, title, lessonId, file));
    }

    @Operation(summary = "Materials of a group, newest first")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "403", description = "Not a member of the group")})
    @GetMapping("/groups/{groupId}/materials")
    public uz.educentor.common.api.ApiResponse<List<MaterialResponse>> list(@PathVariable UUID groupId) {
        return responses.ok(materials.list(groupId));
    }

    @Operation(summary = "Download a material")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "File"),
            @ApiResponse(responseCode = "403", description = "Not a member of the group"),
            @ApiResponse(responseCode = "404", description = "No such material")})
    @GetMapping("/materials/{id}/download")
    public ResponseEntity<InputStreamResource> download(@PathVariable UUID id) {
        MaterialFile file = materials.download(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .contentLength(file.sizeBytes())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(file.fileName(), StandardCharsets.UTF_8).build().toString())
                .body(new InputStreamResource(file.content()));
    }

    @Operation(summary = "Delete a material and its file")
    @ApiResponses({@ApiResponse(responseCode = "204", description = "Deleted"),
            @ApiResponse(responseCode = "403", description = "Not your group")})
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    @DeleteMapping("/materials/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        materials.delete(id);
    }
}
