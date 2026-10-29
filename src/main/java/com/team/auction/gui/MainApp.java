package com.team.auction.gui;

import javafx.application.Application;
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
    // TODO: Sinh viên tự cài đặt khởi động giao diện JavaFX:
    // 1. Đặt tiêu đề cửa sổ qua stage.setTitle(...)
    // 2. Nạp file FXML: Parent root = FXMLLoader.load(getClass().getResource("/fxml/login.fxml"))
    // 3. Khởi tạo Scene với kích thước 640x480 và gắn vào stage
    // 4. Gọi stage.show() để hiển thị cửa sổ
    throw new UnsupportedOperationException("TODO: Cài đặt start()");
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
