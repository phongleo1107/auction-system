package com.team.auction.client.controller;

import com.team.auction.client.ClientApp;
import com.team.auction.client.model.ClientModel;
import com.team.auction.client.util.AuctionCardFactory;
import com.team.auction.client.util.MoneyInputFormatter;
import com.team.auction.protocol.ActionType;
import com.team.auction.protocol.Response;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;

/**
 * Mục tiêu: Điều khiển màn hình Danh sách phiên đấu giá (auction_list.fxml).
 * Lý do: Hiển thị lưới thẻ phiên đấu giá từ Server, lọc theo trạng thái/danh mục, tìm kiếm và điều hướng theo vai trò.
 * Triển khai: Quản lý bộ lọc Sidebar, kết xuất thẻ qua AuctionCardFactory và cập nhật UI bằng Platform.runLater.
 */
public class AuctionListController {

  private static final String STATUS_ALL = "ALL";
  private static final long RESPONSE_TIMEOUT_MS = 5000L;

  @FXML private Label avatarInitialLabel;
  @FXML private Label userSummaryLabel;
  @FXML private Button adminButton;

  @FXML private Button btnStatusAll;
  @FXML private Button btnStatusPending;
  @FXML private Button btnStatusRunning;
  @FXML private Button btnStatusFinished;
  @FXML private Button btnStatusPaid;
  @FXML private Button btnStatusCanceled;

  @FXML private CheckBox cbElectronics;
  @FXML private CheckBox cbArt;
  @FXML private CheckBox cbVehicle;
  @FXML private CheckBox cbFashion;
  @FXML private CheckBox cbCollectible;
  @FXML private CheckBox cbOther;

  @FXML private TextField searchField;
  @FXML private Button refreshButton;
  @FXML private Button createAuctionButton;
  @FXML private FlowPane auctionCardGrid;
  @FXML private Label statusLabel;

  private String selectedStatus = STATUS_ALL;

  /**
   * Mục tiêu: Khởi tạo thông tin thanh đầu trang và hiển thị danh sách phiên khi nạp FXML.
   * Lý do: Đồng bộ thông tin người dùng hiện tại và kết xuất các phiên có sẵn trong bộ nhớ đệm.
   * Triển khai: Cập nhật TopBar và gọi applyFiltersAndRender().
   */
  @FXML
  public void initialize() {
    if (searchField != null) {
      searchField.textProperty().addListener((obs, oldVal, newVal) -> applyFiltersAndRender());
    }
    renderTopBarUser();
    applyFiltersAndRender();
    refreshAuctions();
  }

  /** Cập nhật thông tin tên đăng nhập, vai trò và số dư của người dùng trên TopBar. */
  protected void renderTopBarUser() {
    ClientModel model = ClientModel.getInstance();
    Platform.runLater(() -> {
      String uname = model.getUsername() != null ? model.getUsername() : "khách";
      String roleText = ProfileController.formatRoleDisplay(model.getRole());
      String balanceText = MoneyInputFormatter.formatCommaVnd(model.getBalance());
      if (userSummaryLabel != null) {
        userSummaryLabel.setText(
            String.format("Xin chào, %s (%s) | Số dư: %s", uname, roleText, balanceText));
      }
      if (avatarInitialLabel != null && !uname.isBlank()) {
        avatarInitialLabel.setText(uname.substring(0, 1).toUpperCase(Locale.ROOT));
      }
      if (adminButton != null) {
        boolean isAdmin = model.isAdmin();
        adminButton.setVisible(isAdmin);
        adminButton.setManaged(isAdmin);
      }
    });
  }

  /** Lọc hiển thị tất cả các phiên đấu giá. */
  @FXML
  public void filterStatusAll() {
    selectStatus(STATUS_ALL, btnStatusAll);
  }

  /** Lọc hiển thị các phiên đấu giá sắp diễn ra (PENDING). */
  @FXML
  public void filterStatusPending() {
    selectStatus("PENDING", btnStatusPending);
  }

  /** Lọc hiển thị các phiên đấu giá đang diễn ra (RUNNING). */
  @FXML
  public void filterStatusRunning() {
    selectStatus("RUNNING", btnStatusRunning);
  }

  /** Lọc hiển thị các phiên đấu giá đã kết thúc (FINISHED). */
  @FXML
  public void filterStatusFinished() {
    selectStatus("FINISHED", btnStatusFinished);
  }

  /** Lọc hiển thị các phiên đấu giá đã thanh toán (PAID). */
  @FXML
  public void filterStatusPaid() {
    selectStatus("PAID", btnStatusPaid);
  }

  /** Lọc hiển thị các phiên đấu giá đã huỷ (CANCELED). */
  @FXML
  public void filterStatusCanceled() {
    selectStatus("CANCELED", btnStatusCanceled);
  }

  /** Cập nhật trạng thái bộ lọc hiện tại, tô sáng nút đang chọn và kết xuất lại lưới thẻ. */
  private void selectStatus(String status, Button activeButton) {
    this.selectedStatus = status;
    updateActiveStatusButton(activeButton);
    applyFiltersAndRender();
  }

  /** Đổi styleClass giữa sidebar-btn và sidebar-btn-active cho nhóm nút trạng thái. */
  private void updateActiveStatusButton(Button activeButton) {
    List<Button> buttons = Arrays.asList(
        btnStatusAll,
        btnStatusPending,
        btnStatusRunning,
        btnStatusFinished,
        btnStatusPaid,
        btnStatusCanceled);
    for (Button btn : buttons) {
      if (btn == null) {
        continue;
      }
      btn.getStyleClass().removeAll("sidebar-btn", "sidebar-btn-active");
      btn.getStyleClass().add(btn == activeButton ? "sidebar-btn-active" : "sidebar-btn");
    }
  }

  /**
   * Mục tiêu: Kiểm tra một phiên đấu giá có khớp bộ lọc trạng thái hiện tại hay không.
   * Lý do: Tách hàm lọc thuần để tái sử dụng và viết unit test không cần JavaFX Toolkit.
   * Triển khai: So sánh không phân biệt hoa thường và hỗ trợ cả hai cách viết CANCELED/CANCELLED.
   */
  public static boolean matchesStatusFilter(Map<String, Object> auction, String selectedStatus) {
    if (selectedStatus == null || STATUS_ALL.equalsIgnoreCase(selectedStatus)) {
      return true;
    }
    if (auction == null || auction.get("status") == null) {
      return false;
    }
    String actual = auction.get("status").toString().trim().toUpperCase(Locale.ROOT);
    String target = selectedStatus.trim().toUpperCase(Locale.ROOT);
    if ("CANCELED".equals(target)) {
      return "CANCELED".equals(actual) || "CANCELLED".equals(actual);
    }
    return target.equals(actual);
  }

  /**
   * Mục tiêu: Gom tập hợp các mã danh mục sản phẩm đang được người dùng tích chọn.
   * Lý do: Hỗ trợ lọc đa chọn trên 6 checkbox loại sản phẩm ở Sidebar.
   * Triển khai: Kiểm tra từng CheckBox; nếu không tích ô nào thì trả về tập rỗng (nghĩa là hiện tất cả).
   */
  private Set<String> collectSelectedCategories() {
    Set<String> categories = new HashSet<>();
    if (cbElectronics != null && cbElectronics.isSelected()) {
      categories.add("ELECTRONICS");
    }
    if (cbArt != null && cbArt.isSelected()) {
      categories.add("ART");
    }
    if (cbVehicle != null && cbVehicle.isSelected()) {
      categories.add("VEHICLE");
    }
    if (cbFashion != null && cbFashion.isSelected()) {
      categories.add("FASHION");
    }
    if (cbCollectible != null && cbCollectible.isSelected()) {
      categories.add("COLLECTIBLE");
    }
    if (cbOther != null && cbOther.isSelected()) {
      categories.add("OTHER");
    }
    return categories;
  }

  /**
   * Mục tiêu: Kiểm tra một phiên đấu giá có thuộc tập danh mục đang lọc hay không.
   * Lý do: Tách hàm lọc thuần để kết hợp cùng bộ lọc trạng thái và dễ viết unit test.
   * Triển khai: Nếu tập selectedCategories rỗng thì khớp tất cả; ngược lại so khớp mã category/itemCategory.
   */
  public static boolean matchesCategoryFilter(
      Map<String, Object> auction, Set<String> selectedCategories) {
    if (selectedCategories == null || selectedCategories.isEmpty()) {
      return true;
    }
    if (auction == null) {
      return false;
    }
    Object raw = auction.get("category") != null ? auction.get("category") : auction.get("itemCategory");
    String actual = raw != null ? raw.toString().trim().toUpperCase(Locale.ROOT) : "OTHER";
    return selectedCategories.contains(actual);
  }

  /**
   * Mục tiêu: Kiểm tra một phiên đấu giá có khớp từ khóa tìm kiếm theo tên sản phẩm hoặc mã phiên hay không.
   * Lý do: Tách hàm tìm kiếm thuần để lọc tức thì khi người dùng gõ trên thanh tìm kiếm và dễ viết unit test.
   * Triển khai: Chuyển về chữ thường và kiểm tra contains trên auctionId, id, itemName, name, title.
   */
  public static boolean matchesSearchQuery(Map<String, Object> auction, String query) {
    if (query == null || query.isBlank()) {
      return true;
    }
    if (auction == null) {
      return false;
    }
    String q = query.trim().toLowerCase(Locale.ROOT);
    for (String key : Arrays.asList("itemName", "name", "title", "auctionId", "id")) {
      Object val = auction.get(key);
      if (val != null && val.toString().toLowerCase(Locale.ROOT).contains(q)) {
        return true;
      }
    }
    return false;
  }

  /**
   * Mục tiêu: Áp dụng các bộ lọc hiện tại lên danh sách phiên trong ClientModel và kết xuất Card Grid.
   * Lý do: Phản hồi ngay lập tức khi người dùng đổi bộ lọc trạng thái, danh mục hoặc từ khóa tìm kiếm.
   * Triển khai: Lọc cachedAuctions theo trạng thái + danh mục + từ khóa và cập nhật auctionCardGrid trên JavaFX Application Thread.
   */
  protected void applyFiltersAndRender() {
    List<Map<String, Object>> allAuctions = ClientModel.getInstance().getCachedAuctions();
    Set<String> selectedCategories = collectSelectedCategories();
    String query = searchField != null ? searchField.getText() : "";
    List<Map<String, Object>> filtered = allAuctions.stream()
        .filter(a -> matchesStatusFilter(a, selectedStatus))
        .filter(a -> matchesCategoryFilter(a, selectedCategories))
        .filter(a -> matchesSearchQuery(a, query))
        .toList();

    Platform.runLater(() -> {
      if (auctionCardGrid == null) {
        return;
      }
      auctionCardGrid.getChildren().clear();
      if (filtered.isEmpty()) {
        Label emptyLabel = new Label("Không có phiên đấu giá nào phù hợp bộ lọc hiện tại.");
        emptyLabel.getStyleClass().add("text-muted");
        auctionCardGrid.getChildren().add(emptyLabel);
      } else {
        for (Map<String, Object> auction : filtered) {
          auctionCardGrid.getChildren().add(AuctionCardFactory.createCard(auction, this::openAuctionDetail));
        }
      }
      if (statusLabel != null) {
        statusLabel.setText("Hiển thị " + filtered.size() + " / " + allAuctions.size() + " phiên đấu giá.");
      }
    });
  }

  /**
   * Mục tiêu: Lưu mã phiên được chọn vào ClientModel và chuyển sang Phòng đấu giá chi tiết.
   * Lý do: Giúp BiddingController biết chính xác phiên nào cần tải dữ liệu và đăng ký nhận push realtime.
   * Triển khai: Gọi setSelectedAuctionId(auctionId) rồi ClientApp.switchScene("bidding.fxml").
   */
  protected void openAuctionDetail(String auctionId) {
    if (auctionId == null || auctionId.isBlank()) {
      return;
    }
    ClientModel.getInstance().setSelectedAuctionId(auctionId);
    ClientApp.switchScene("bidding.fxml");
  }

  /** Xử lý khi người dùng tích/bỏ tích các checkbox loại sản phẩm. */
  @FXML
  public void onCategoryFilterChanged() {
    applyFiltersAndRender();
  }

  /**
   * Mục tiêu: Gửi yêu cầu LIST_AUCTIONS bất đồng bộ lên Server để tải danh sách phiên mới nhất.
   * Lý do: Thay thế hoàn toàn dữ liệu mẫu bằng dữ liệu thật từ Server mà không làm đơ giao diện.
   * Triển khai: Chạy luồng nền gọi ClientModel.sendAndWait(LIST_AUCTIONS), cập nhật cache và gọi applyFiltersAndRender().
   */
  @FXML
  public void refreshAuctions() {
    ClientModel model = ClientModel.getInstance();
    if (!model.isConnected()) {
      Platform.runLater(() -> {
        if (statusLabel != null) {
          statusLabel.setText("Chưa kết nối tới máy chủ để tải danh sách phiên.");
        }
      });
      return;
    }

    Platform.runLater(() -> {
      if (refreshButton != null) {
        refreshButton.setDisable(true);
      }
      if (statusLabel != null) {
        statusLabel.setText("Đang tải danh sách phiên từ máy chủ...");
      }
    });

    Thread worker = new Thread(() -> {
      try {
        Response res = model.sendAndWait(
            ActionType.LIST_AUCTIONS.name(), Collections.emptyMap(), RESPONSE_TIMEOUT_MS);
        if (res != null && res.isSuccess()) {
          List<Map<String, Object>> parsed = parseAuctionList(res.getData());
          model.setCachedAuctions(parsed);
          applyFiltersAndRender();
        } else {
          String err = (res != null && res.getMessage() != null)
              ? res.getMessage()
              : "Không thể tải danh sách phiên từ máy chủ.";
          Platform.runLater(() -> {
            if (statusLabel != null) {
              statusLabel.setText(err);
            }
          });
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      } finally {
        Platform.runLater(() -> {
          if (refreshButton != null) {
            refreshButton.setDisable(false);
          }
        });
      }
    }, "client-list-auctions-worker");
    worker.setDaemon(true);
    worker.start();
  }

  /** Chuyển đổi dữ liệu phản hồi JSON từ LIST_AUCTIONS sang danh sách Map chuẩn. */
  private List<Map<String, Object>> parseAuctionList(Object rawData) {
    List<Map<String, Object>> result = new ArrayList<>();
    Object listObj = rawData;
    if (rawData instanceof Map<?, ?> wrapper && wrapper.get("auctions") instanceof List<?>) {
      listObj = wrapper.get("auctions");
    }
    if (!(listObj instanceof List<?> rawList)) {
      return result;
    }
    for (Object item : rawList) {
      if (item instanceof Map<?, ?> rawMap) {
        Map<String, Object> converted = new HashMap<>();
        rawMap.forEach((k, v) -> {
          if (k != null) {
            converted.put(k.toString(), v);
          }
        });
        result.add(converted);
      }
    }
    return result;
  }

  /** Mở phòng đấu giá chi tiết cho phiên đang được chọn. */
  @FXML
  public void handlePlaceBid() {
    String selectedId = ClientModel.getInstance().getSelectedAuctionId();
    if (selectedId != null && !selectedId.isBlank()) {
      openAuctionDetail(selectedId);
    }
  }

  /**
   * Mục tiêu: Điều hướng sang bảng điều khiển Quản trị viên nếu tài khoản có quyền ADMIN.
   * Lý do: Phân quyền hiển thị và truy cập giữa Normal User và Admin phía Client.
   * Triển khai: Kiểm tra ClientModel.isAdmin() trước khi gọi ClientApp.switchScene("admin_panel.fxml").
   */
  @FXML
  public void goToAdmin() {
    if (!ClientModel.getInstance().isAdmin()) {
      return;
    }
    ClientApp.switchScene("admin_panel.fxml");
  }

  /**
   * Mục tiêu: Chuyển sang màn hình thông tin tài khoản cá nhân (profile.fxml).
   * Lý do: Cho phép người dùng xem số dư, doanh thu, nạp tiền và đổi mật khẩu.
   * Triển khai: Gọi ClientApp.switchScene("profile.fxml").
   */
  @FXML
  public void goToProfile() {
    ClientApp.switchScene("profile.fxml");
  }

  /**
   * Mục tiêu: Chuyển sang màn hình Dashboard người bán (seller_dashboard.fxml).
   * Lý do: Cho phép người dùng thêm sản phẩm và tạo phiên đấu giá mới khi bấm "+ Tạo phiên".
   * Triển khai: Gọi ClientApp.switchScene("seller_dashboard.fxml").
   */
  @FXML
  public void goToSellerDashboard() {
    ClientApp.switchScene("seller_dashboard.fxml");
  }

  /**
   * Mục tiêu: Đăng xuất khỏi phiên hiện tại, gửi LOGOUT tới Server và xóa dữ liệu phiên cục bộ.
   * Lý do: Giải phóng tài nguyên Socket và bảo vệ tài khoản khi rời khỏi sàn đấu giá.
   * Triển khai: Chạy luồng nền gửi LOGOUT, gọi ClientModel.clearSession() rồi chuyển về login.fxml.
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
    }, "client-logout-worker");
    worker.setDaemon(true);
    worker.start();
  }
}
