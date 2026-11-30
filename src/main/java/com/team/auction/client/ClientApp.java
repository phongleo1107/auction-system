package com.team.auction.client;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Mục tiêu: Điểm khởi chạy ứng dụng JavaFX phía Client và điều phối chuyển cảnh FXML.
 * Lý do: Quản lý Stage chính và nạp CSS dùng chung cho mọi màn hình.
 * Triển khai: Nạp login.fxml làm màn hình đầu tiên và cung cấp switchScene(fxmlName).
 */
public class ClientApp extends Application {

  private static Stage primaryStage;

  /** Khởi tạo Stage chính và hiển thị màn hình đăng nhập ban đầu. */
  @Override
  public void start(Stage stage) throws Exception {
    primaryStage = stage;
    primaryStage.setTitle("Online Auction System");
    switchScene("login.fxml");
    primaryStage.show();
  }

  /** Nạp tệp FXML cùng CSS dùng chung và chuyển cảnh trên Stage chính. */
  public static void switchScene(String fxmlFile) {
    try {
      Parent root = FXMLLoader.load(ClientApp.class.getResource("/fxml/" + fxmlFile));
      Scene scene = new Scene(root);
      var css = ClientApp.class.getResource("/css/style.css");
      if (css != null) {
        scene.getStylesheets().add(css.toExternalForm());
      }
      primaryStage.setScene(scene);
      primaryStage.centerOnScreen();
    } catch (Exception e) {
      throw new RuntimeException("Không thể chuyển màn hình " + fxmlFile + ": " + e.getMessage(), e);
    }
  }

  /** Điểm vào chính khởi chạy ứng dụng JavaFX phía Client. */
  public static void main(String[] args) {
    launch(args);
  }
}
