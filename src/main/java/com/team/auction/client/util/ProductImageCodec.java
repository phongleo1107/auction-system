package com.team.auction.client.util;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.Base64;
import java.util.Iterator;
import javafx.scene.image.Image;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;

/**
 * Mục tiêu: Mã hóa/giải mã ảnh sản phẩm dạng Base64 Data URI gọn nhẹ để đồng bộ ảnh giữa Seller và mọi Bidder qua JSON.
 * Lý do: Đường dẫn tệp cục bộ (file:///) trên máy Seller không truy cập được từ máy Bidder khác qua mạng LAN.
 * Triển khai: Thu nhỏ ảnh mượt bằng Graphics2D (tối đa 360x240), nén JPEG thích ứng dưới giới hạn 64KB NDJSON và gắn/tách thẻ trong mô tả.
 */
public final class ProductImageCodec {

  public static final String DATA_URI_PREFIX = "data:image/";
  public static final String BASE64_MARKER = ";base64,";
  public static final String DESC_MARKER_START = "[[IMG_DATA:";
  public static final String DESC_MARKER_END = "]]";

  private static final int MAX_WIDTH = 360;
  private static final int MAX_HEIGHT = 240;
  private static final int MAX_DATA_URI_CHARS = 42_000;

  /** Ngăn khởi tạo lớp tiện ích tĩnh ProductImageCodec. */
  private ProductImageCodec() {}

  /**
   * Mục tiêu: Đọc tệp ảnh từ máy tính, thu nhỏ mượt và nén thành chuỗi Data URI JPEG gọn nhẹ.
   * Lý do: Đảm bảo ảnh truyền qua gói tin JSON NDJSON không vượt ngưỡng 65.536 byte của ClientHandler.
   * Triển khai: Vẽ lên BufferedImage nền trắng, thử lần lượt các mức chất lượng JPEG 0.82 -> 0.65 -> 0.50 -> 0.35.
   */
  public static String encodeFileToDataUri(File file) throws IOException {
    if (file == null || !file.exists() || !file.isFile()) {
      return null;
    }
    BufferedImage source = ImageIO.read(file);
    if (source == null) {
      return null;
    }
    return encodeBufferedImageToDataUri(source);
  }

  /**
   * Mục tiêu: Chuyển đổi BufferedImage sang chuỗi Data URI JPEG Base64 nằm trong giới hạn dung lượng.
   * Lý do: Tách hàm xử lý bộ nhớ giúp dễ viết unit test mà không cần phụ thuộc tệp ảnh bên ngoài.
   * Triển khai: Thu nhỏ giữ nguyên tỉ lệ, nén JPEG thích ứng và mã hóa Base64.
   */
  public static String encodeBufferedImageToDataUri(BufferedImage source) throws IOException {
    if (source == null) {
      return null;
    }
    BufferedImage resized = resizeFit(source, MAX_WIDTH, MAX_HEIGHT);
    float[] qualities = {0.82f, 0.68f, 0.52f, 0.38f};
    for (float q : qualities) {
      byte[] jpegBytes = compressJpeg(resized, q);
      String dataUri = "data:image/jpeg;base64," + Base64.getEncoder().encodeToString(jpegBytes);
      if (dataUri.length() <= MAX_DATA_URI_CHARS) {
        return dataUri;
      }
    }
    BufferedImage smaller = resizeFit(source, 240, 160);
    byte[] fallbackBytes = compressJpeg(smaller, 0.45f);
    return "data:image/jpeg;base64," + Base64.getEncoder().encodeToString(fallbackBytes);
  }

  /**
   * Mục tiêu: Gắn chuỗi ảnh Data URI vào cuối mô tả sản phẩm bằng thẻ đánh dấu chuẩn.
   * Lý do: Cho phép đồng bộ ảnh sản phẩm tới mọi Client (Bidder/Admin) qua trường description sẵn có trên Server.
   * Triển khai: Nối thẻ [[IMG_DATA:...]] nếu dataUri hợp lệ và chưa vượt giới hạn kích thước.
   */
  public static String embedImageInDescription(String description, String dataUri) {
    String cleanDesc = stripImageMarker(description);
    if (dataUri == null || dataUri.isBlank()) {
      return cleanDesc;
    }
    String marker = DESC_MARKER_START + dataUri.trim() + DESC_MARKER_END;
    if (cleanDesc.isEmpty()) {
      return marker;
    }
    return cleanDesc + "\n" + marker;
  }

  /**
   * Mục tiêu: Trích xuất chuỗi ảnh Data URI được nhúng trong mô tả sản phẩm (nếu có).
   * Lý do: Giúp máy Bidder đọc lại ảnh do Seller tải lên từ trường itemDescription trả về bởi Server.
   * Triển khai: Tìm cặp thẻ [[IMG_DATA: ... ]] và trả về phần chuỗi bên trong.
   */
  public static String extractImageDataUri(String description) {
    if (description == null || description.isBlank()) {
      return null;
    }
    int startIdx = description.indexOf(DESC_MARKER_START);
    if (startIdx < 0) {
      return null;
    }
    int contentStart = startIdx + DESC_MARKER_START.length();
    int endIdx = description.indexOf(DESC_MARKER_END, contentStart);
    if (endIdx < 0) {
      return null;
    }
    String extracted = description.substring(contentStart, endIdx).trim();
    return extracted.isBlank() ? null : extracted;
  }

  /**
   * Mục tiêu: Loại bỏ thẻ ảnh nhúng [[IMG_DATA:...]] để lấy mô tả thuần hiển thị cho người dùng.
   * Lý do: Tránh hiển thị chuỗi Base64 dài lên nhãn mô tả sản phẩm trong Phòng đấu giá.
   * Triển khai: Cắt bỏ đoạn từ [[IMG_DATA: tới ]] và trim khoảng trắng thừa.
   */
  public static String stripImageMarker(String description) {
    if (description == null || description.isBlank()) {
      return "";
    }
    int startIdx = description.indexOf(DESC_MARKER_START);
    if (startIdx < 0) {
      return description.trim();
    }
    int endIdx = description.indexOf(DESC_MARKER_END, startIdx + DESC_MARKER_START.length());
    if (endIdx < 0) {
      return description.substring(0, startIdx).trim();
    }
    String before = description.substring(0, startIdx);
    String after = description.substring(endIdx + DESC_MARKER_END.length());
    return (before + after).trim();
  }

  /**
   * Mục tiêu: Nạp đối tượng JavaFX Image từ Data URI Base64 hoặc URL/classpath thông thường.
   * Lý do: JavaFX Image(String) mặc định không giải mã trực tiếp chuẩn data:image/...;base64,...
   * Triển khai: Nếu là Data URI thì giải mã Base64 sang ByteArrayInputStream; ngược lại nạp qua URL chuẩn.
   */
  public static Image loadJavaFxImage(String imageSource) {
    if (imageSource == null || imageSource.isBlank()) {
      return null;
    }
    String trimmed = imageSource.trim();
    if (trimmed.startsWith(DATA_URI_PREFIX)) {
      int markerIdx = trimmed.indexOf(BASE64_MARKER);
      if (markerIdx < 0) {
        return null;
      }
      String base64Part = trimmed.substring(markerIdx + BASE64_MARKER.length()).trim();
      byte[] bytes = Base64.getDecoder().decode(base64Part);
      return new Image(new ByteArrayInputStream(bytes));
    }
    return new Image(trimmed, 0, 0, true, true, false);
  }

  /** Thu nhỏ ảnh giữ nguyên tỉ lệ khung hình với nội suy Bicubic sắc nét trên nền trắng. */
  private static BufferedImage resizeFit(BufferedImage src, int maxW, int maxH) {
    int srcW = src.getWidth();
    int srcH = src.getHeight();
    double scale = Math.min(1.0, Math.min((double) maxW / srcW, (double) maxH / srcH));
    int dstW = Math.max(1, (int) Math.round(srcW * scale));
    int dstH = Math.max(1, (int) Math.round(srcH * scale));

    BufferedImage dst = new BufferedImage(dstW, dstH, BufferedImage.TYPE_INT_RGB);
    Graphics2D g = dst.createGraphics();
    try {
      g.setColor(Color.WHITE);
      g.fillRect(0, 0, dstW, dstH);
      g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
      g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
      g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      g.drawImage(src, 0, 0, dstW, dstH, null);
    } finally {
      g.dispose();
    }
    return dst;
  }

  /** Nén BufferedImage sang mảng byte JPEG theo hệ số chất lượng chỉ định (0.0 - 1.0). */
  private static byte[] compressJpeg(BufferedImage image, float quality) throws IOException {
    ByteArrayOutputStream baos = new ByteArrayOutputStream();
    Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpg");
    if (!writers.hasNext()) {
      ImageIO.write(image, "jpg", baos);
      return baos.toByteArray();
    }
    ImageWriter writer = writers.next();
    try (ImageOutputStream ios = ImageIO.createImageOutputStream(baos)) {
      writer.setOutput(ios);
      ImageWriteParam param = writer.getDefaultWriteParam();
      if (param.canWriteCompressed()) {
        param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        param.setCompressionQuality(quality);
      }
      writer.write(null, new IIOImage(image, null, null), param);
    } finally {
      writer.dispose();
    }
    return baos.toByteArray();
  }
}
