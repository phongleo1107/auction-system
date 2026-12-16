package com.team.auction.client;

import com.team.auction.client.model.ClientModel;
import com.team.auction.client.util.ThemeManager;
import java.net.URL;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Mục tiêu: Điểm khởi chạy ứng dụng JavaFX phía Client và điều phối chuyển cảnh FXML an toàn đa luồng.
 * Lý do: Quản lý tập trung Stage chính, nạp CSS dùng chung và đóng kết nối Socket khi thoát app.
 * Triển khai: Nạp login.fxml làm màn hình đầu tiên, cung cấp switchScene(...) tự bọc Platform.runLater.
 */
public class ClientApp extends Application {

  private static final String DEFAULT_TITLE = "Hệ thống Đấu giá Trực tuyến";
  private static final double AUTH_WIDTH = 960;
  private static final double AUTH_HEIGHT = 620;
  private static final double MAIN_WIDTH = 1200;
  private static final double MAIN_HEIGHT = 760;

  private static Stage primaryStage;

  /**
   * Mục tiêu: Khởi tạo Stage chính và hiển thị màn hình đăng nhập ban đầu.
   * Lý do: Cung cấp điểm bắt đầu đồng nhất và đảm bảo giải phóng Socket khi người dùng đóng cửa sổ.
   * Triển khai: Lưu primaryStage, gắn sự kiện onCloseRequest để gọi ClientModel.disconnect() rồi nạp login.fxml.
   */
  @Override
  public void start(Stage stage) {
    primaryStage = stage;
    primaryStage.setTitle(DEFAULT_TITLE);
    primaryStage.setMinWidth(820);
    primaryStage.setMinHeight(560);
    primaryStage.setOnCloseRequest(event -> ClientModel.getInstance().disconnect());
    switchScene("login.fxml");
    primaryStage.show();
  }

  /**
   * Mục tiêu: Đóng kết nối mạng khi vòng đời JavaFX Application kết thúc.
   * Lý do: Tránh giữ lại kết nối Socket treo phía Server sau khi Client thoát.
   * Triển khai: Gọi ClientModel.getInstance().disconnect().
   */
  @Override
  public void stop() {
    ClientModel.getInstance().disconnect();
  }

  /**
   * Mục tiêu: Chuyển sang màn hình FXML chỉ định với kích thước mặc định phù hợp loại màn hình.
   * Lý do: Giữ chữ ký ngắn gọn cho các Controller gọi chuyển cảnh nhanh.
   * Triển khai: Tự chọn kích thước gọn cho login/register và kích thước rộng cho các màn hình nghiệp vụ.
   */
  public static void switchScene(String fxmlFile) {
    boolean isAuthScreen = "login.fxml".equals(fxmlFile) || "register.fxml".equals(fxmlFile);
    double width = isAuthScreen ? AUTH_WIDTH : MAIN_WIDTH;
    double height = isAuthScreen ? AUTH_HEIGHT : MAIN_HEIGHT;
    switchScene(fxmlFile, width, height, DEFAULT_TITLE);
  }

  /**
   * Mục tiêu: Nạp tệp FXML cùng style.css dùng chung và chuyển cảnh an toàn trên JavaFX Application Thread.
   * Lý do: Ngăn lỗi IllegalStateException khi luồng mạng gọi chuyển màn hình sau khi nhận Response.
   * Triển khai: Kiểm tra Platform.isFxApplicationThread(); nếu đang ở luồng nền thì đẩy vào Platform.runLater().
   */
  public static void switchScene(String fxmlFile, double width, double height, String title) {
    if (!Platform.isFxApplicationThread()) {
      Platform.runLater(() -> switchScene(fxmlFile, width, height, title));
      return;
    }
    if (primaryStage == null) {
      return;
    }
    try {
      URL fxmlUrl = ClientApp.class.getResource("/fxml/" + fxmlFile);
      if (fxmlUrl == null) {
        throw new IllegalStateException("Không tìm thấy tệp /fxml/" + fxmlFile);
      }
      Parent root = FXMLLoader.load(fxmlUrl);
      Scene scene = new Scene(root, width, height);
      URL cssUrl = ClientApp.class.getResource("/css/style.css");
      if (cssUrl != null) {
        scene.getStylesheets().add(cssUrl.toExternalForm());
      }
      ThemeManager.applyTheme(scene);
      if (title != null && !title.isBlank()) {
        primaryStage.setTitle(title);
      }
      primaryStage.setScene(scene);
      primaryStage.centerOnScreen();
    } catch (Exception e) {
      throw new RuntimeException(
          "Không thể chuyển màn hình " + fxmlFile + ": " + e.getMessage(), e);
    }
  }

  /**
   * Mục tiêu: Lấy Stage chính hiện tại của ứng dụng Client.
   * Lý do: Hỗ trợ các Controller mở hộp thoại FileChooser gắn với cửa sổ cha.
   * Triển khai: Trả về tham chiếu static primaryStage.
   */
  public static Stage getPrimaryStage() {
    return primaryStage;
  }

  /** Điểm vào chính khởi chạy ứng dụng JavaFX phía Client. */
  public static void main(String[] args) {
    launch(args);
  }
}
