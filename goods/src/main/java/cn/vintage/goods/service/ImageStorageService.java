package cn.vintage.goods.service;

import cn.vintage.core.exception.BusinessException;
import cn.vintage.core.model.ReturnNo;
import com.mongodb.client.gridfs.model.GridFSFile;
import lombok.RequiredArgsConstructor;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.gridfs.GridFsTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ImageStorageService {

    public static final long MAX_BYTES = 10 * 1024 * 1024;

    private final ObjectProvider<GridFsTemplate> gridFsProvider;

    public record StoredImage(byte[] bytes, String contentType) {}

    public String store(MultipartFile file, Long userId) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ReturnNo.FIELD_NOTVALID, "请选择要上传的图片");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new BusinessException(ReturnNo.IMG_SIZE_EXCEED, "单张图片不能超过 10MB");
        }
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new BusinessException(ReturnNo.INTERNAL_SERVER_ERR, "读取图片失败");
        }
        String contentType = detectImageType(bytes);
        if (contentType == null) {
            throw new BusinessException(ReturnNo.IMG_FORMAT_ERROR, "仅支持 JPG、PNG、WebP、GIF 图片");
        }
        GridFsTemplate gridFs = gridFs();
        Document metadata = new Document("ownerId", userId);
        ObjectId id = gridFs.store(new ByteArrayInputStream(bytes),
                UUID.randomUUID() + extension(contentType), contentType, metadata);
        return "/goods/uploads/" + id.toHexString();
    }

    public StoredImage load(String id) {
        if (!ObjectId.isValid(id)) {
            throw new BusinessException(ReturnNo.RESOURCE_ID_NOTEXIST, "图片不存在");
        }
        GridFsTemplate gridFs = gridFs();
        GridFSFile file = gridFs.findOne(Query.query(Criteria.where("_id").is(new ObjectId(id))));
        if (file == null) {
            throw new BusinessException(ReturnNo.RESOURCE_ID_NOTEXIST, "图片不存在");
        }
        var resource = gridFs.getResource(file);
        try {
            byte[] bytes = resource.getInputStream().readAllBytes();
            String contentType = resource.getContentType();
            if (contentType == null || contentType.isBlank()) contentType = "application/octet-stream";
            return new StoredImage(bytes, contentType);
        } catch (IOException | IllegalStateException e) {
            throw new BusinessException(ReturnNo.INTERNAL_SERVER_ERR, "读取图片失败");
        }
    }

    private GridFsTemplate gridFs() {
        GridFsTemplate gridFs = gridFsProvider.getIfAvailable();
        if (gridFs == null) {
            throw new BusinessException(ReturnNo.INTERNAL_SERVER_ERR, "图片存储服务未配置");
        }
        return gridFs;
    }

    private static String detectImageType(byte[] b) {
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if (b.length >= 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G'
                && b[4] == 0x0D && b[5] == 0x0A && b[6] == 0x1A && b[7] == 0x0A) {
            return "image/png";
        }
        if (b.length >= 6 && b[0] == 'G' && b[1] == 'I' && b[2] == 'F' && b[3] == '8'
                && (b[4] == '7' || b[4] == '9') && b[5] == 'a') {
            return "image/gif";
        }
        if (b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') {
            return "image/webp";
        }
        return null;
    }

    private static String extension(String contentType) {
        return switch (contentType) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/gif" -> ".gif";
            case "image/webp" -> ".webp";
            default -> "";
        };
    }
}
