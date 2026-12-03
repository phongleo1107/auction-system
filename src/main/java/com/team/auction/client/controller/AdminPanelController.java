package com.team.auction.client.controller;

import com.team.auction.client.ClientApp;
import com.team.auction.client.model.ClientModel;
import com.team.auction.client.util.MoneyInputFormatter;
import com.team.auction.protocol.ActionType;
import com.team.auction.protocol.Response;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

/**
 * Mục tiêu: Điều khiển Bảng điều khiển Quản trị viên (admin_panel.fxml).
 * Lý do: Hỗ trợ Admin quản lý người dùng (tìm kiếm, khóa/mở khóa) và quản lý phiên đấu giá (đóng cưỡng bức).
 * Triển khai: Gọi LIST_USERS, BAN_USER, UNBAN_USER, LIST_AUCTIONS và ADMIN_CLOSE_AUCTION bất đồng bộ qua ClientModel.
 */
public class AdminPanelController {

  protected static final long RESPONSE_TIMEOUT_MS = 5000L;

  @FXML protected Label adminUserLabel;

  @FXML protected TextField userSearchField;
  @FXML protected Button refreshUsersButton;
  @FXML protected TableView<Map<String, Object>> usersTable;
  @FXML protected TableColumn<Map<String, Object>, String> colUsername;
  @FXML protected TableColumn<Map<String, Object>, String> colEmail;
  @FXML protected TableColumn<Map<String, Object>, String> colFullName;
  @FXML protected TableColumn<Map<String, Object>, String> colRole;
  @FXML protected TableColumn<Map<String, Object>, String> colUserStatus;
  @FXML protected TableColumn<Map<String, Object>, String> colBalance;
  @FXML protected TableColumn<Map<String, Object>, String> colRevenue;
  @FXML protected TableColumn<Map<String, Object>, Void> colUserAction;
  @FXML protected Label userStatusLabel;

  @FXML protected TextField auctionSearchField;
  @FXML protected Button refreshAuctionsButton;
  @FXML protected TableView<Map<String, Object>> auctionsTable;
  @FXML protected TableColumn<Map<String, Object>, String> colAuctionId;
  @FXML protected TableColumn<Map<String, Object>, String> colAuctionItemName;
  @FXML protected TableColumn<Map<String, Object>, String> colAuctionPrice;
  @FXML protected TableColumn<Map<String, Object>, String> colAuctionBids;
  @FXML protected TableColumn<Map<String, Object>, String> colAuctionStatus;
  @FXML protected TableColumn<Map<String, Object>, Void> colAuctionAction;
  @FXML protected Label auctionStatusLabel;

  protected List<Map<String, Object>> allUsers = new ArrayList<>();
  protected List<Map<String, Object>> allAuctions = new ArrayList<>();

  /**
   * Mục tiêu: Khởi tạo các bảng quản trị, thanh tìm kiếm và nạp dữ liệu từ Server.
   * Lý do: Chuẩn bị sẵn bảng người dùng/phiên và lắng nghe bộ lọc tìm kiếm tức thì.
   * Triển khai: Cấu hình bảng người dùng, gắn listener cho ô tìm kiếm và gọi handleRefreshUsers().
   */
  @FXML
  public void initialize() {
    ClientModel model = ClientModel.getInstance();
    if (adminUserLabel != null && model.getUsername() != null) {
      adminUserLabel.setText(model.getUsername() + " (ADMIN)");
    }
    configureUsersTable();
    if (userSearchField != null) {
      userSearchField.textProperty().addListener((obs, oldVal, newVal) -> renderFilteredUsers());
    }
    handleRefreshUsers();
  }

  /**
   * Mục tiêu: Cấu hình 8 cột của bảng Quản lý người dùng kèm nút Khóa / Mở khóa.
   * Lý do: Cho phép Admin nhìn toàn bộ thông tin tài khoản và khóa/mở khóa chỉ với 1 lần nhấn.
   * Triển khai: Gắn cellValueFactory cho 7 cột dữ liệu và cellFactory tùy biến cho cột Hành động.
   */
  protected void configureUsersTable() {
    if (colUsername != null) {
      colUsername.setCellValueFactory(c -> new SimpleStringProperty(readString(c.getValue(), "username")));
    }
    if (colEmail != null) {
      colEmail.setCellValueFactory(c -> new SimpleStringProperty(readString(c.getValue(), "email")));
    }
    if (colFullName != null) {
      colFullName.setCellValueFactory(c -> new SimpleStringProperty(readString(c.getValue(), "fullName", "name")));
    }
    if (colRole != null) {
      colRole.setCellValueFactory(c -> new SimpleStringProperty(
          ProfileController.formatRoleDisplay(readString(c.getValue(), "role"))));
    }
    if (colUserStatus != null) {
      colUserStatus.setCellValueFactory(c -> new SimpleStringProperty(
          ProfileController.formatStatusDisplay(readString(c.getValue(), "status"))));
    }
    if (colBalance != null) {
      colBalance.setCellValueFactory(c -> new SimpleStringProperty(
          MoneyInputFormatter.formatCommaVnd(readBigDecimal(c.getValue(), "balance"))));
    }
    if (colRevenue != null) {
      colRevenue.setCellValueFactory(c -> new SimpleStringProperty(
          MoneyInputFormatter.formatCommaVnd(readBigDecimal(c.getValue(), "revenue"))));
    }
    if (colUserAction != null) {
      colUserAction.setCellFactory(col -> new TableCell<>() {
        private final Button actionBtn = new Button("Khóa");

        {
          actionBtn.getStyleClass().add("btn-outline");
          actionBtn.setOnAction(e -> {
            Map<String, Object> row = getTableView().getItems().get(getIndex());
            String uid = readString(row, "userId", "id");
            boolean isBanned = "BANNED".equalsIgnoreCase(readString(row, "status"));
            toggleUserBanAsync(uid, !isBanned);
          });
        }

        @Override
        protected void updateItem(Void item, boolean empty) {
          super.updateItem(item, empty);
          if (empty || getIndex() < 0 || getIndex() >= getTableView().getItems().size()) {
            setGraphic(null);
            return;
          }
          Map<String, Object> row = getTableView().getItems().get(getIndex());
          boolean isBanned = "BANNED".equalsIgnoreCase(readString(row, "status"));
          boolean isAdminRow = "ADMIN".equalsIgnoreCase(readString(row, "role"));
          actionBtn.setText(isBanned ? "Mở khóa" : "🔒 Khóa");
          actionBtn.setDisable(isAdminRow);
          setGraphic(actionBtn);
        }
      });
    }
  }

  /**
   * Mục tiêu: Tải danh sách toàn bộ người dùng (LIST_USERS) bất đồng bộ từ Server.
   * Lý do: Giúp Admin cập nhật dữ liệu mới nhất mà không chặn JavaFX Application Thread.
   * Triển khai: Gửi LIST_USERS qua ClientModel.sendAndWait(), lưu vào allUsers và gọi renderFilteredUsers().
   */
  @FXML
  public void handleRefreshUsers() {
    ClientModel model = ClientModel.getInstance();
    if (!model.isConnected()) {
      setStatus(userStatusLabel, "Chưa kết nối tới máy chủ để tải danh sách người dùng.");
      return;
    }
    setButtonDisabled(refreshUsersButton, true);
    setStatus(userStatusLabel, "Đang tải danh sách người dùng...");

    Thread worker = new Thread(() -> {
      try {
        Response res = model.sendAndWait(
            ActionType.LIST_USERS.name(), Collections.emptyMap(), RESPONSE_TIMEOUT_MS);
        if (res != null && res.isSuccess()) {
          allUsers = parseMapList(res.getData(), "users");
          renderFilteredUsers();
        } else {
          String err = (res != null && res.getMessage() != null)
              ? res.getMessage()
              : "Không thể tải danh sách người dùng.";
          setStatus(userStatusLabel, err);
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      } finally {
        setButtonDisabled(refreshUsersButton, false);
      }
    }, "client-admin-list-users");
    worker.setDaemon(true);
    worker.start();
  }

  /** Lọc danh sách người dùng theo ô tìm kiếm và đổ vào usersTable trên JavaFX Application Thread. */
  protected void renderFilteredUsers() {
    String query = userSearchField != null ? userSearchField.getText() : "";
    List<Map<String, Object>> filtered = allUsers.stream()
        .filter(u -> matchesUserSearch(u, query))
        .toList();
    Platform.runLater(() -> {
      if (usersTable != null) {
        usersTable.setItems(FXCollections.observableArrayList(filtered));
      }
      if (userStatusLabel != null) {
        userStatusLabel.setText("Đã tải " + filtered.size() + " người dùng.");
      }
    });
  }

  /**
   * Mục tiêu: Kiểm tra một bản ghi người dùng có khớp từ khóa tìm kiếm theo username hoặc email không.
   * Lý do: Tách hàm lọc thuần để tìm kiếm tức thì và dễ viết unit test.
   * Triển khai: So khớp không phân biệt hoa thường trên các khóa username, email và fullName.
   */
  public static boolean matchesUserSearch(Map<String, Object> user, String query) {
    if (query == null || query.isBlank()) {
      return true;
    }
    if (user == null) {
      return false;
    }
    String q = query.trim().toLowerCase(Locale.ROOT);
    for (String key : List.of("username", "email", "fullName", "name")) {
      Object val = user.get(key);
      if (val != null && val.toString().toLowerCase(Locale.ROOT).contains(q)) {
        return true;
      }
    }
    return false;
  }

  /**
   * Mục tiêu: Gửi yêu cầu BAN_USER hoặc UNBAN_USER bất đồng bộ để khóa/mở khóa tài khoản người dùng.
   * Lý do: Thực thi quyền kiểm soát người dùng của Admin và làm mới bảng ngay khi thành công.
   * Triển khai: Gửi payload chứa userId trên luồng nền và gọi lại handleRefreshUsers().
   */
  protected void toggleUserBanAsync(String userId, boolean ban) {
    ClientModel model = ClientModel.getInstance();
    if (userId == null || userId.isBlank() || !model.isConnected()) {
      return;
    }
    String action = ban ? ActionType.BAN_USER.name() : ActionType.UNBAN_USER.name();
    setStatus(userStatusLabel, ban ? "Đang khóa tài khoản..." : "Đang mở khóa tài khoản...");

    Thread worker = new Thread(() -> {
      try {
        Map<String, Object> payload = new HashMap<>();
        payload.put("userId", userId);

        Response res = model.sendAndWait(action, payload, RESPONSE_TIMEOUT_MS);
        if (res != null && res.isSuccess()) {
          handleRefreshUsers();
        } else {
          String err = (res != null && res.getMessage() != null)
              ? res.getMessage()
              : "Thao tác cập nhật trạng thái tài khoản thất bại.";
          setStatus(userStatusLabel, err);
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      }
    }, "client-admin-ban-worker");
    worker.setDaemon(true);
    worker.start();
  }

  /** Tải lại danh sách phiên đấu giá cho màn hình quản trị (hoàn thiện ở Commit 46). */
  @FXML
  public void handleRefreshAuctions() {
    // Sẽ hoàn thiện ở bước kế tiếp
  }

  /**
   * Mục tiêu: Điều hướng quay lại màn hình danh sách phiên đấu giá.
   * Lý do: Cho phép Admin quay về xem sàn đấu giá bình thường.
   * Triển khai: Gọi ClientApp.switchScene("auction_list.fxml").
   */
  @FXML
  public void goBack() {
    ClientApp.switchScene("auction_list.fxml");
  }

  /**
   * Mục tiêu: Đăng xuất khỏi tài khoản Admin và xóa sạch phiên đăng nhập.
   * Lý do: Đảm bảo an toàn tài khoản quản trị khi rời khỏi màn hình Admin Panel.
   * Triển khai: Gửi LOGOUT bất đồng bộ, gọi ClientModel.clearSession() và chuyển về login.fxml.
   */
  @FXML
  public void handleLogout() {
    ClientModel model = ClientModel.getInstance();
    Thread worker = new Thread(() -> {
      try {
        if (model.isConnected()) {
          model.sendAndWait(ActionType.LOGOUT.name(), Collections.emptyMap(), 2000L);
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      } finally {
        model.clearSession();
        ClientApp.switchScene("login.fxml");
      }
    }, "client-admin-logout");
    worker.setDaemon(true);
    worker.start();
  }

  /** Chuyển đổi phản hồi JSON sang danh sách Map chuẩn. */
  protected List<Map<String, Object>> parseMapList(Object rawData, String wrapperKey) {
    Object listObj = rawData;
    if (rawData instanceof Map<?, ?> wrapper && wrapper.get(wrapperKey) instanceof List<?>) {
      listObj = wrapper.get(wrapperKey);
    }
    if (!(listObj instanceof List<?> rawList)) {
      return Collections.emptyList();
    }
    List<Map<String, Object>> result = new ArrayList<>();
    for (Object entry : rawList) {
      if (entry instanceof Map<?, ?> map) {
        Map<String, Object> converted = new HashMap<>();
        map.forEach((k, v) -> {
          if (k != null) {
            converted.put(k.toString(), v);
          }
        });
        result.add(converted);
      }
    }
    return result;
  }

  /** Đọc chuỗi đầu tiên hợp lệ từ Map theo danh sách khóa ưu tiên. */
  protected static String readString(Map<String, Object> map, String... keys) {
    if (map == null) {
      return "";
    }
    for (String key : keys) {
      Object val = map.get(key);
      if (val != null && !val.toString().isBlank()) {
        return val.toString().trim();
      }
    }
    return "";
  }

  /** Đọc giá trị BigDecimal từ Map theo danh sách khóa ưu tiên. */
  protected static BigDecimal readBigDecimal(Map<String, Object> map, String... keys) {
    if (map == null) {
      return BigDecimal.ZERO;
    }
    for (String key : keys) {
      Object val = map.get(key);
      if (val != null) {
        try {
          return new BigDecimal(val.toString());
        } catch (NumberFormatException ignored) {
          // Thử khóa tiếp theo
        }
      }
    }
    return BigDecimal.ZERO;
  }

  /** Cập nhật nhãn trạng thái chân trang an toàn trên JavaFX Application Thread. */
  protected void setStatus(Label label, String text) {
    Platform.runLater(() -> {
      if (label != null) {
        label.setText(text != null ? text : "");
      }
    });
  }

  /** Khóa hoặc mở lại Button an toàn trên JavaFX Application Thread. */
  protected void setButtonDisabled(Button button, boolean disabled) {
    Platform.runLater(() -> {
      if (button != null) {
        button.setDisable(disabled);
      }
    });
  }
}
