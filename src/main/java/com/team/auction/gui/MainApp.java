package com.team.auction.gui;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

/** Điểm khởi động JavaFX của ứng dụng client. */
public class MainApp extends Application {
  /** Nạp màn hình đăng nhập từ FXML và hiển thị. */
  @Override
  public void start(Stage stage) throws Exception {
    FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/login.fxml"));
    stage.setTitle("VNA Online Auction - Đăng nhập");
    stage.setScene(new Scene(loader.load(), 900, 550));
    stage.setResizable(false);
    stage.show();
  }

  /** Khởi động ứng dụng JavaFX. */
  public static void main(String[] args) {
    launch(args);
  }
}
