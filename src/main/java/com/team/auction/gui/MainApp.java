package com.team.auction.gui;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Điểm khởi động JavaFX của ứng dụng client theo yêu cầu Bài 5.
 */
public class MainApp extends Application {

  /**
   * Cài đặt phương thức start(Stage stage) hiển thị màn hình đăng nhập.
   */
  @Override
  public void start(Stage stage) throws Exception {
    stage.setTitle("Online Auction System - Đấu Giá Trực Tuyến");
    Parent root = FXMLLoader.load(getClass().getResource("/fxml/login.fxml"));
    stage.setScene(new Scene(root, 640, 480));
    stage.show();
  }

  /**
   * Khởi động ứng dụng JavaFX.
   */
  public static void main(String[] args) {
    launch(args);
  }
}
