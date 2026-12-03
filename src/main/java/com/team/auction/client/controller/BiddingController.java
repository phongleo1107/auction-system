package com.team.auction.client.controller;

import com.team.auction.client.ClientApp;
import com.team.auction.client.model.ClientModel;
import com.team.auction.client.util.AuctionCardFactory;
import com.team.auction.client.util.MoneyInputFormatter;
import com.team.auction.protocol.ActionType;
import com.team.auction.protocol.Response;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;

/**
 * Mục tiêu: Điều khiển màn hình Phòng đấu giá chi tiết (bidding.fxml).
 * Lý do: Hiển thị thông tin sản phẩm, giá, đếm ngược, đặt giá thủ công/Auto-Bid, biểu đồ LineChart và lịch sử bid.
 * Triển khai: Tải dữ liệu bất đồng bộ qua ClientModel và cập nhật mọi thành phần UI bằng Platform.runLater.
 */
public class BiddingController {

  protected static final long RESPONSE_TIMEOUT_MS = 5000L;

  @FXML protected Label statusBadgeLabel;
  @FXML protected Label countdownLabel;

  @FXML protected ImageView itemImageView;
  @FXML protected Label itemNameLabel;
  @FXML protected Label categoryLabel;
  @FXML protected Label descriptionLabel;
  @FXML protected Label sellerLabel;
  @FXML protected Label startingPriceLabel;
  @FXML protected Label currentPriceLabel;
  @FXML protected Label minIncrementLabel;
  @FXML protected Label bidCountLabel;
  @FXML protected Label leaderLabel;

  @FXML protected VBox winnerBannerBox;
  @FXML protected Label winnerPayAmountLabel;
  @FXML protected Label winnerPenaltyLabel;
  @FXML protected Label winnerCountdownLabel;
  @FXML protected Button payNowButton;
  @FXML protected Button forfeitButton;

  @FXML protected TextField bidAmountField;
  @FXML protected Button placeBidButton;
  @FXML protected Label bidMessageLabel;

  @FXML protected TextField autoBidMaxField;
  @FXML protected TextField autoBidStepField;
  @FXML protected Button setAutoBidButton;
  @FXML protected Button cancelAutoBidButton;
  @FXML protected Label autoBidMessageLabel;

  @FXML protected LineChart<String, Number> priceChart;
  @FXML protected CategoryAxis timeAxis;
  @FXML protected NumberAxis priceAxis;
  @FXML protected ListView<String> bidHistoryListView;

  protected String auctionId;
  protected String sellerId;
  protected String sellerUsername;
  protected String currentStatus = "RUNNING";
  protected BigDecimal startingPrice = BigDecimal.ZERO;
  protected BigDecimal currentPrice = BigDecimal.ZERO;
  protected BigDecimal minIncrement = BigDecimal.ZERO;
  protected int bidCount;
  protected String currentWinner;
  protected LocalDateTime endTime;

  /**
   * Mục tiêu: Khởi tạo màn hình Phòng đấu giá, gắn bộ định dạng tiền và tải chi tiết phiên từ Server.
   * Lý do: Hiển thị ngay dữ liệu thật của phiên đang được chọn trên ClientModel.
   * Triển khai: Gắn MoneyInputFormatter cho các ô tiền và gọi loadAuctionDetailAsync().
   */
  @FXML
  public void initialize() {
    MoneyInputFormatter.attach(bidAmountField);
    MoneyInputFormatter.attach(autoBidMaxField);
    MoneyInputFormatter.attach(autoBidStepField);
    this.auctionId = ClientModel.getInstance().getSelectedAuctionId();
    loadAuctionDetailAsync();
  }

  /**
   * Mục tiêu: Tải thông tin chi tiết phiên (GET_AUCTION) và đăng ký theo dõi (WATCH_AUCTION) trên luồng nền.
   * Lý do: Không chặn luồng giao diện JavaFX khi chờ dữ liệu JSON từ Server.
   * Triển khai: Gửi GET_AUCTION qua ClientModel.sendAndWait(), nạp dữ liệu vào state và renderAuctionDetails().
   */
  protected void loadAuctionDetailAsync() {
    ClientModel model = ClientModel.getInstance();
    if (auctionId == null || auctionId.isBlank() || !model.isConnected()) {
      return;
    }

    Thread worker = new Thread(() -> {
      try {
        Map<String, Object> payload = new HashMap<>();
        payload.put("auctionId", auctionId);

        model.sendRequest(ActionType.WATCH_AUCTION.name(), payload);
        Response res = model.sendAndWait(ActionType.GET_AUCTION.name(), payload, RESPONSE_TIMEOUT_MS);
        if (res != null && res.isSuccess() && res.getData() instanceof Map<?, ?> map) {
          applyAuctionMap(map);
          renderAuctionDetails(map);
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      }
    }, "client-auction-detail-worker");
    worker.setDaemon(true);
    worker.start();
  }

  /** Cập nhật các trường trạng thái phiên đấu giá từ Map dữ liệu JSON. */
  protected void applyAuctionMap(Map<?, ?> map) {
    this.sellerId = readString(map, "sellerId");
    this.sellerUsername = readString(map, "sellerUsername", "sellerName", "sellerId");
    String status = readString(map, "status");
    if (!status.isBlank()) {
      this.currentStatus = status;
    }
    this.startingPrice = readBigDecimal(map, "startingPrice");
    this.currentPrice = readBigDecimal(map, "currentPrice", "startingPrice");
    this.minIncrement = readBigDecimal(map, "minBidIncrement", "minIncrement", "step");
    this.bidCount = readInt(map, "bidCount", "totalBids");
    this.currentWinner = readString(map, "currentWinnerUsername", "currentWinnerName", "currentWinnerId");
    String endTimeRaw = readString(map, "endTime");
    if (!endTimeRaw.isBlank()) {
      try {
        this.endTime = LocalDateTime.parse(endTimeRaw);
      } catch (Exception ignored) {
        // Giữ nguyên endTime nếu chuỗi thời gian không phải ISO-8601
      }
    }
  }

  /**
   * Mục tiêu: Hiển thị chi tiết sản phẩm, người bán, giá khởi điểm, giá hiện tại, bước nhảy và người dẫn đầu.
   * Lý do: Cập nhật đồng bộ toàn bộ thông tin trên cột trái của phòng đấu giá.
   * Triển khai: Bọc toàn bộ thao tác đổi text và nạp ảnh trong Platform.runLater().
   */
  protected void renderAuctionDetails(Map<?, ?> map) {
    String itemName = readString(map, "itemName", "name", "title");
    String category = readString(map, "category", "itemCategory");
    String description = readString(map, "description");
    String imageUrl = readString(map, "imageUrl", "imagePath");

    Platform.runLater(() -> {
      if (itemNameLabel != null && !itemName.isBlank()) {
        itemNameLabel.setText(itemName);
      }
      if (categoryLabel != null) {
        categoryLabel.setText(AuctionCardFactory.formatCategoryDisplay(category));
      }
      if (descriptionLabel != null) {
        descriptionLabel.setText(description);
      }
      if (sellerLabel != null) {
        sellerLabel.setText("Người bán: " + (sellerUsername.isBlank() ? "-" : sellerUsername));
      }
      if (startingPriceLabel != null) {
        startingPriceLabel.setText(MoneyInputFormatter.formatCommaVnd(startingPrice));
      }
      if (currentPriceLabel != null) {
        currentPriceLabel.setText(MoneyInputFormatter.formatCommaVnd(currentPrice));
      }
      if (minIncrementLabel != null) {
        minIncrementLabel.setText(MoneyInputFormatter.formatCommaVnd(minIncrement));
      }
      if (bidCountLabel != null) {
        bidCountLabel.setText(String.valueOf(bidCount));
      }
      if (leaderLabel != null) {
        leaderLabel.setText(currentWinner.isBlank() ? "Chưa có" : currentWinner);
      }
      if (itemImageView != null && !imageUrl.isBlank()) {
        try {
          Image img = new Image(imageUrl, 320, 172, true, true, true);
          if (!img.isError()) {
            itemImageView.setImage(img);
          }
        } catch (IllegalArgumentException ignored) {
          // Bỏ qua nếu URL ảnh không hợp lệ
        }
      }
    });
  }

  /** Gửi yêu cầu đặt giá thủ công cho phiên đấu giá hiện tại. */
  @FXML
  public void handlePlaceBid() {
    // Sẽ hoàn thiện ở bước kế tiếp
  }

  /** Gửi yêu cầu cài đặt đặt giá tự động cho phiên hiện tại. */
  @FXML
  public void handleSetAutoBid() {
    // Sẽ hoàn thiện ở bước kế tiếp
  }

  /** Huỷ cấu hình đặt giá tự động hiện tại. */
  @FXML
  public void handleCancelAutoBid() {
    // Sẽ hoàn thiện ở bước kế tiếp
  }

  /** Xử lý thanh toán khi người dùng thắng phiên đấu giá. */
  @FXML
  public void handlePayWinner() {
    // Sẽ hoàn thiện ở bước kế tiếp
  }

  /** Xử lý từ bỏ nhận hàng và chịu phí phạt 40% giá khởi điểm. */
  @FXML
  public void handleForfeitWinner() {
    // Sẽ hoàn thiện ở bước kế tiếp
  }

  /**
   * Mục tiêu: Hủy theo dõi phiên hiện tại và điều hướng quay lại màn hình danh sách phiên đấu giá.
   * Lý do: Tránh nhận thông báo push thừa sau khi người dùng đã rời khỏi phòng đấu giá.
   * Triển khai: Gửi UNWATCH_AUCTION qua ClientModel và gọi ClientApp.switchScene("auction_list.fxml").
   */
  @FXML
  public void goBack() {
    ClientModel model = ClientModel.getInstance();
    if (auctionId != null && !auctionId.isBlank() && model.isConnected()) {
      Map<String, Object> payload = new HashMap<>();
      payload.put("auctionId", auctionId);
      model.sendRequest(ActionType.UNWATCH_AUCTION.name(), payload);
    }
    ClientApp.switchScene("auction_list.fxml");
  }

  /** Hiển thị thông báo lỗi hoặc thành công lên Label an toàn trên JavaFX Application Thread. */
  protected void setLabelMessage(Label target, String message, boolean isError) {
    Platform.runLater(() -> {
      if (target == null) {
        return;
      }
      target.getStyleClass().removeAll("text-error", "text-success");
      target.getStyleClass().add(isError ? "text-error" : "text-success");
      target.setText(message != null ? message : "");
    });
  }

  /** Đọc chuỗi đầu tiên hợp lệ từ Map theo danh sách khóa ưu tiên. */
  protected static String readString(Map<?, ?> map, String... keys) {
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
  protected static BigDecimal readBigDecimal(Map<?, ?> map, String... keys) {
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

  /** Đọc giá trị số nguyên từ Map theo danh sách khóa ưu tiên. */
  protected static int readInt(Map<?, ?> map, String... keys) {
    if (map == null) {
      return 0;
    }
    for (String key : keys) {
      Object val = map.get(key);
      if (val instanceof Number num) {
        return num.intValue();
      }
      if (val != null) {
        try {
          return (int) Double.parseDouble(val.toString());
        } catch (NumberFormatException ignored) {
          // Thử khóa tiếp theo
        }
      }
    }
    return 0;
  }
}
