package com.team.auction.gui;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Mục đích: Điểm khởi động chính của ứng dụng giao diện JavaFX phía Client.
 * Lý do: Là lớp kế thừa Application bắt buộc để thiết lập môi trường đồ họa JavaFX.
 * Triển khai: Kế thừa Application, override phương thức start(Stage) nạp file FXML đăng nhập vào Scene.
 */
public class MainApp extends Application {

  /**
   * Mục đích: Khởi tạo và hiển thị cửa sổ giao diện chính của ứng dụng.
   * Lý do: Nạp màn hình đầu tiên (màn hình đăng nhập) cho người dùng thao tác.
   * Triển khai: Tạo FXMLLoader nạp /fxml/login.fxml, đặt Scene vào Stage và gọi stage.show().
   */
  @Override
  public void start(Stage stage) throws Exception {
    stage.setTitle("Online Auction System - Đấu Giá Trực Tuyến");
    try {
      Parent root = FXMLLoader.load(getClass().getResource("/fxml/login.fxml"));
      stage.setScene(new Scene(root, 640, 480));
    } catch (Exception e) {
      // Fallback hiển thị nếu FXML đang được hoàn thiện
      stage.setScene(new Scene(new javafx.scene.control.Label("Đang tải giao diện..."), 640, 480));
    }
    stage.show();
  }

  /**
   * Mục đích: Điểm vào (entry point) của chương trình Java phía Client.
   * Lý do: Gọi phương thức launch() để khởi động luồng ứng dụng JavaFX Application Thread.
   * Triển khai: Gọi Application.launch(args).
   */
  public static void main(String[] args) {
    launch(args);
  }
}
