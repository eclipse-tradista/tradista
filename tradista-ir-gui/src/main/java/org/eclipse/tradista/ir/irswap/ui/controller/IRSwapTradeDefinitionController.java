package org.eclipse.tradista.ir.irswap.ui.controller;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.eclipse.tradista.core.book.model.Book;
import org.eclipse.tradista.core.book.service.BookBusinessDelegate;
import org.eclipse.tradista.core.book.ui.controller.TradistaBookPieChart;
import org.eclipse.tradista.core.cashflow.model.CashFlow;
import org.eclipse.tradista.core.cashflow.ui.controller.CashFlowProperty;
import org.eclipse.tradista.core.common.exception.TradistaBusinessException;
import org.eclipse.tradista.core.common.exception.TradistaTechnicalException;
import org.eclipse.tradista.core.common.ui.controller.TradistaTradeBookingController;
import org.eclipse.tradista.core.common.ui.publisher.TradistaPublisher;
import org.eclipse.tradista.core.common.ui.util.TradistaGUIUtil;
import org.eclipse.tradista.core.common.ui.view.TradistaAlert;
import org.eclipse.tradista.core.common.util.DateUtil;
import org.eclipse.tradista.core.currency.model.Currency;
import org.eclipse.tradista.core.daycountconvention.model.DayCountConvention;
import org.eclipse.tradista.core.index.model.Index;
import org.eclipse.tradista.core.interestpayment.model.InterestPayment;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.marketdata.model.InterestRateCurve;
import org.eclipse.tradista.core.marketdata.model.QuoteType;
import org.eclipse.tradista.core.marketdata.model.QuoteValue;
import org.eclipse.tradista.core.marketdata.ui.controller.QuoteProperty;
import org.eclipse.tradista.core.marketdata.ui.publisher.MarketDataPublisher;
import org.eclipse.tradista.core.pricing.pricer.Parameterizable;
import org.eclipse.tradista.core.pricing.pricer.Pricer;
import org.eclipse.tradista.core.pricing.pricer.PricerMeasure;
import org.eclipse.tradista.core.pricing.pricer.PricingParameter;
import org.eclipse.tradista.core.pricing.service.PricerBusinessDelegate;
import org.eclipse.tradista.core.tenor.model.Tenor;
import org.eclipse.tradista.core.trade.model.Trade;
import org.eclipse.tradista.ir.irswap.model.IRSwapTrade;
import org.eclipse.tradista.ir.irswap.model.SingleCurrencyIRSwapTrade;
import org.eclipse.tradista.ir.irswap.service.IRSwapPricerBusinessDelegate;
import org.eclipse.tradista.ir.irswap.service.IRSwapTradeBusinessDelegate;
import org.eclipse.tradista.legalentity.service.LegalEntityBusinessDelegate;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.util.Callback;

/********************************************************************************
 * Copyright (c) 2016 Olivier Asuncion
 * 
 * This program and the accompanying materials are made available under the
 * terms of the Apache License, Version 2.0 which is available at
 * https://www.apache.org/licenses/LICENSE-2.0.
 * 
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 * License for the specific language governing permissions and limitations under
 * the License.
 * 
 * SPDX-License-Identifier: Apache-2.0
 ********************************************************************************/

public class IRSwapTradeDefinitionController extends TradistaTradeBookingController {

	@FXML
	private ComboBox<Trade.Direction> buySell;

	@FXML
	private DatePicker maturityDate;

	@FXML
	private ComboBox<Tenor> maturityTenor;

	@FXML
	private ComboBox<Tenor> paymentFrequency;

	@FXML
	private ComboBox<Tenor> receptionFrequency;

	@FXML
	private ComboBox<Index> referenceRateIndex;

	@FXML
	private ComboBox<Tenor> referenceRateIndexTenor;

	@FXML
	private TextField receptionSpread;

	@FXML
	private ComboBox<DayCountConvention> paymentDayCountConvention;

	@FXML
	private ComboBox<DayCountConvention> receptionDayCountConvention;

	@FXML
	private ComboBox<InterestPayment> paymentInterestPayment;

	@FXML
	private ComboBox<InterestPayment> receptionInterestPayment;

	@FXML
	private ComboBox<InterestPayment> paymentInterestFixing;

	@FXML
	private Label paymentInterestFixingLabel;

	@FXML
	private ComboBox<InterestPayment> receptionInterestFixing;

	@FXML
	private CheckBox interestsToPayFixed;

	@FXML
	private TextField fixedInterestRate;

	@FXML
	private DatePicker tradeDate;

	@FXML
	private DatePicker settlementDate;

	@FXML
	private TextField notionalAmount;

	@FXML
	private ComboBox<Currency> currency;

	@FXML
	private ComboBox<LegalEntity> counterparty;

	@FXML
	private ComboBox<Book> book;

	@FXML
	private ComboBox<PricingParameter> pricingParameter;

	@FXML
	private ComboBox<PricerMeasure> pricingMeasure;

	@FXML
	private ComboBox<String> pricingMethod;

	@FXML
	private ComboBox<Currency> pricingCurrency;

	@FXML
	private DatePicker pricingDate;

	@FXML
	private Label pricerLabel;

	@FXML
	private Label result;

	@FXML
	private Label paymentReferenceRateIndexLabel;

	@FXML
	private Label paymentReferenceRateIndexTenorLabel;

	@FXML
	private Label paymentSpreadLabel;

	@FXML
	private Label paymentFixedInterestRateLabel;

	@FXML
	private ComboBox<Index> paymentReferenceRateIndex;

	@FXML
	private ComboBox<Tenor> paymentReferenceRateIndexTenor;

	@FXML
	private TextField paymentSpread;

	@FXML
	private Label pricerQuoteSetLabel;

	// Quotes

	@FXML
	private TableColumn<QuoteProperty, String> quoteName;

	@FXML
	private TableColumn<QuoteProperty, String> quoteDate;

	@FXML
	private TableColumn<QuoteProperty, String> quoteType;

	@FXML
	private TableColumn<QuoteProperty, String> quoteBid;

	@FXML
	private TableColumn<QuoteProperty, String> quoteAsk;

	@FXML
	private TableColumn<QuoteProperty, String> quoteOpen;

	@FXML
	private TableColumn<QuoteProperty, String> quoteClose;

	@FXML
	private TableColumn<QuoteProperty, String> quoteHigh;

	@FXML
	private TableColumn<QuoteProperty, String> quoteLow;

	@FXML
	private TableColumn<QuoteProperty, String> quoteLast;

	@FXML
	private TableColumn<QuoteProperty, String> quoteEnteredDate;

	@FXML
	private TableColumn<QuoteProperty, String> quoteSourceName;

	@FXML
	private TableView<CashFlowProperty> cashFlowsTable;

	@FXML
	private TableColumn<CashFlowProperty, String> cfDate;

	@FXML
	private TableColumn<CashFlowProperty, String> cfPurpose;

	@FXML
	private TableColumn<CashFlowProperty, String> cfDirection;

	@FXML
	private TableColumn<CashFlowProperty, String> cfAmount;

	@FXML
	private TableColumn<CashFlowProperty, String> cfCurrency;

	@FXML
	private TableColumn<CashFlowProperty, String> cfDiscountedAmount;

	@FXML
	private TableColumn<CashFlowProperty, String> cfDiscountFactor;

	private LegalEntityBusinessDelegate legalEntityBusinessDelegate;

	private PricerBusinessDelegate pricerBusinessDelegate;

	private IRSwapTradeBusinessDelegate irSwapTradeBusinessDelegate;

	private IRSwapPricerBusinessDelegate irSwapPricerBusinessDelegate;

	private BookBusinessDelegate bookBusinessDelegate;

	@FXML
	private TextField load;

	@FXML
	private Label tradeId;

	@FXML
	private Button saveButton;

	@FXML
	private Button copyButton;

	private SingleCurrencyIRSwapTrade trade;

	@FXML
	private Label tradeType;

	@FXML
	private Label cfPricingDate;

	@FXML
	private Label cfDiscountCurve;

	@FXML
	private Button generate;

	@FXML
	private TradistaBookPieChart bookChartPane;

	// This method is called by the FXMLLoader when initialization is complete
	public void initialize() {

		super.initialize();

		quoteValues = Collections.synchronizedSet(HashSet.newHashSet(2));
		tradeType.setText("IR Swap trade");

		pricerBusinessDelegate = new PricerBusinessDelegate();
		legalEntityBusinessDelegate = new LegalEntityBusinessDelegate();
		irSwapTradeBusinessDelegate = new IRSwapTradeBusinessDelegate();
		irSwapPricerBusinessDelegate = new IRSwapPricerBusinessDelegate();
		bookBusinessDelegate = new BookBusinessDelegate();

		tradeDate.setValue(LocalDate.now());

		// Quotes initialization
		quoteName.setCellValueFactory(cellData -> cellData.getValue().getName());
		quoteDate.setCellValueFactory(cellData -> cellData.getValue().getDate());
		quoteType.setCellValueFactory(cellData -> cellData.getValue().getType());

		quoteBid.setCellValueFactory(cellData -> cellData.getValue().getBid());
		quoteAsk.setCellValueFactory(cellData -> cellData.getValue().getAsk());
		quoteOpen.setCellValueFactory(cellData -> cellData.getValue().getOpen());
		quoteClose.setCellValueFactory(cellData -> cellData.getValue().getClose());
		quoteHigh.setCellValueFactory(cellData -> cellData.getValue().getHigh());
		quoteLow.setCellValueFactory(cellData -> cellData.getValue().getLow());
		quoteLast.setCellValueFactory(cellData -> cellData.getValue().getLast());
		quoteEnteredDate.setCellValueFactory(cellData -> cellData.getValue().getEnteredDate());
		quoteSourceName.setCellValueFactory(cellData -> cellData.getValue().getSourceName());

		// CashFlows table
		cfDate.setCellValueFactory(cellData -> cellData.getValue().getDate());
		cfAmount.setCellValueFactory(cellData -> cellData.getValue().getAmount());
		cfCurrency.setCellValueFactory(cellData -> cellData.getValue().getCurrency());
		cfPurpose.setCellValueFactory(cellData -> cellData.getValue().getPurpose());
		cfDirection.setCellValueFactory(cellData -> cellData.getValue().getDirection());
		cfDiscountedAmount.setCellValueFactory(cellData -> cellData.getValue().getDiscountedAmount());
		cfDiscountFactor.setCellValueFactory(cellData -> cellData.getValue().getDiscountFactor());

		selectedQuoteSet.valueProperty().addListener((_, _, nv) -> {
			if (nv != null) {
				String irSwapRate = null;
				String irSwapReferenceRate = null;
				String irSwapPaymentReferenceRate = null;
				if (referenceRateIndex.getValue() != null && referenceRateIndexTenor.getValue() != null) {
					irSwapRate = IRSwapTrade.IR_SWAP + "." + referenceRateIndex.getValue().getName() + "."
							+ referenceRateIndexTenor.getValue() + "%";
					irSwapReferenceRate = Index.INDEX + "." + referenceRateIndex.getValue().getName() + "."
							+ referenceRateIndexTenor.getValue() + "%";
				}
				if (!interestsToPayFixed.isSelected()) {
					if (paymentReferenceRateIndex.getValue() != null
							&& paymentReferenceRateIndexTenor.getValue() != null) {
						irSwapPaymentReferenceRate = Index.INDEX + "." + paymentReferenceRateIndex.getValue() + "."
								+ paymentReferenceRateIndexTenor.getValue() + "%";
					}
					fillQuotesTable(nv, selectedQuoteDate.getValue(), irSwapRate, irSwapReferenceRate,
							irSwapPaymentReferenceRate);
				}
			}
		});

		selectedQuoteDate.valueProperty().addListener((_, _, nv) -> {
			if (nv != null) {
				String irSwapRate = null;
				String irSwapReferenceRate = null;
				String irSwapPaymentReferenceRate = null;
				if (referenceRateIndex.getValue() != null && referenceRateIndexTenor.getValue() != null) {
					irSwapRate = IRSwapTrade.IR_SWAP + "." + referenceRateIndex.getValue().getName() + "."
							+ referenceRateIndexTenor.getValue() + "%";
					irSwapReferenceRate = Index.INDEX + "." + referenceRateIndex.getValue().getName() + "."
							+ referenceRateIndexTenor.getValue() + "%";
				}
				if (!interestsToPayFixed.isSelected()) {
					if (paymentReferenceRateIndex.getValue() != null
							&& paymentReferenceRateIndexTenor.getValue() != null) {
						irSwapPaymentReferenceRate = Index.INDEX + "." + paymentReferenceRateIndex.getValue() + "."
								+ paymentReferenceRateIndexTenor.getValue() + "%";
					}
				}
				fillQuotesTable(selectedQuoteSet.getValue(), nv, irSwapRate, irSwapReferenceRate,
						irSwapPaymentReferenceRate);
			}
		});

		referenceRateIndex.getSelectionModel().selectedItemProperty().addListener((_, _, nv) -> {
			if (selectedQuoteDate.getValue() != null) {
				String irSwapRate = null;
				String irSwapReferenceRate = null;
				String irSwapPaymentReferenceRate = null;
				if (nv != null && referenceRateIndexTenor.getValue() != null) {
					irSwapRate = IRSwapTrade.IR_SWAP + "." + nv.getName() + "." + referenceRateIndexTenor.getValue()
							+ "%";
					irSwapReferenceRate = Index.INDEX + "." + nv.getName() + "." + referenceRateIndexTenor.getValue()
							+ "%";
				}
				if (!interestsToPayFixed.isSelected()) {
					if (paymentReferenceRateIndex.getValue() != null
							&& paymentReferenceRateIndexTenor.getValue() != null) {
						irSwapPaymentReferenceRate = Index.INDEX + "." + paymentReferenceRateIndex.getValue().getName()
								+ "+" + paymentReferenceRateIndexTenor.getValue() + "%";
					}
				}
				fillQuotesTable(selectedQuoteSet.getValue(), selectedQuoteDate.getValue(), irSwapRate,
						irSwapReferenceRate, irSwapPaymentReferenceRate);
			}
		});

		referenceRateIndexTenor.getSelectionModel().selectedItemProperty().addListener((_, _, nv) -> {
			if (selectedQuoteDate.getValue() != null) {
				String irSwapRate = null;
				String irSwapReferenceRate = null;
				String irSwapPaymentReferenceRate = null;
				if (nv != null && referenceRateIndex.getValue() != null) {
					irSwapRate = IRSwapTrade.IR_SWAP + "." + referenceRateIndex.getValue().getName() + "." + nv + "%";
					irSwapReferenceRate = Index.INDEX + "." + referenceRateIndex.getValue().getName() + "." + nv + "%";
				}
				if (!interestsToPayFixed.isSelected()) {
					if (paymentReferenceRateIndex.getValue() != null
							&& paymentReferenceRateIndexTenor.getValue() != null) {
						irSwapPaymentReferenceRate = Index.INDEX + "." + paymentReferenceRateIndex.getValue().getName()
								+ "." + paymentReferenceRateIndexTenor.getValue() + "%";
					}
				}
				fillQuotesTable(selectedQuoteSet.getValue(), selectedQuoteDate.getValue(), irSwapRate,
						irSwapReferenceRate, irSwapPaymentReferenceRate);
			}
		});

		paymentReferenceRateIndex.getSelectionModel().selectedItemProperty().addListener((_, _, nv) -> {
			if (selectedQuoteDate.getValue() != null) {
				String irSwapRate = null;
				String irSwapReferenceRate = null;
				String irSwapPaymentReferenceRate = null;
				if (referenceRateIndex.getValue() != null && referenceRateIndexTenor.getValue() != null) {
					irSwapRate = IRSwapTrade.IR_SWAP + "." + referenceRateIndex.getValue().getName() + "."
							+ referenceRateIndexTenor.getValue() + "%";
					irSwapReferenceRate = Index.INDEX + "." + referenceRateIndex.getValue().getName() + "."
							+ referenceRateIndexTenor.getValue() + "%";
				}
				if (!interestsToPayFixed.isSelected()) {
					if (nv != null && paymentReferenceRateIndexTenor.getValue() != null) {
						irSwapPaymentReferenceRate = Index.INDEX + "." + nv.getName() + "."
								+ paymentReferenceRateIndexTenor.getValue() + "%";
					}
				}
				fillQuotesTable(selectedQuoteSet.getValue(), selectedQuoteDate.getValue(), irSwapRate,
						irSwapReferenceRate, irSwapPaymentReferenceRate);
			}
		});

		paymentReferenceRateIndexTenor.getSelectionModel().selectedItemProperty().addListener((_, _, nv) -> {
			if (selectedQuoteDate.getValue() != null) {
				String irSwapRate = null;
				String irSwapReferenceRate = null;
				String irSwapPaymentReferenceRate = null;
				if (referenceRateIndex.getValue() != null && referenceRateIndexTenor.getValue() != null) {
					irSwapRate = IRSwapTrade.IR_SWAP + "." + referenceRateIndex.getValue().getName() + "."
							+ referenceRateIndexTenor.getValue() + "%";
					irSwapReferenceRate = Index.INDEX + "." + referenceRateIndex.getValue().getName() + "."
							+ referenceRateIndexTenor.getValue() + "%";
				}
				if (!interestsToPayFixed.isSelected()) {
					if (paymentReferenceRateIndex.getValue() != null && nv != null) {
						irSwapPaymentReferenceRate = Index.INDEX + "." + paymentReferenceRateIndex.getValue().getName()
								+ "." + nv + "%";
					}
				}
				fillQuotesTable(selectedQuoteSet.getValue(), selectedQuoteDate.getValue(), irSwapRate,
						irSwapReferenceRate, irSwapPaymentReferenceRate);
			}
		});

		pricingDate.setOnAction(
				_ -> cfPricingDate.setText(pricingDate.getValue().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))));

		pricingDate.setValue(LocalDate.now());
		cfPricingDate.setText(LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));

		book.getSelectionModel().selectedItemProperty().addListener((_, _, nv) -> {
			if (nv != null) {
				bookChartPane.updateBookChart(nv);
			}
		});

		pricingMeasure.getSelectionModel().selectedItemProperty().addListener((_, _, nv) -> {
			// nv is null when we do "setItems" in
			// the first call of the refresh method
			if (nv != null) {
				TradistaGUIUtil.fillComboBox(pricerBusinessDelegate.getAllPricingMethods(nv), pricingMethod);
			}
		});

		TradistaGUIUtil.fillCurrencyComboBox(currency, pricingCurrency);

		pricingParameter.getSelectionModel().selectedItemProperty().addListener((_, _, nv) -> {
			// nv is null when we do "setItems" in
			// the first call of the refresh method
			if (nv != null) {
				Pricer pricer = null;
				try {
					pricer = pricerBusinessDelegate.getPricer(IRSwapTrade.IR_SWAP, nv);
				} catch (TradistaBusinessException _) {
					// Will never happen in this case.
				}
				TradistaGUIUtil.fillComboBox(pricer.getPricerMeasures(), pricingMeasure);
				pricerLabel.setText(pricer.getClass().getAnnotation(Parameterizable.class).name());
				pricerQuoteSetLabel.setText(nv.getQuoteSet().getName());

				if (currency.getValue() != null) {
					InterestRateCurve discountCurve = nv.getDiscountCurve(currency.getValue());
					if (discountCurve != null) {
						cfDiscountCurve.setText(discountCurve.getName());
						TradistaGUIUtil.unapplyWarningStyle(cfDiscountCurve);
					} else {
						cfDiscountCurve.setText(String.format(
								"Pricing Parameters Set '%s' doesn't contain a discount curve for currency %s.",
								nv.getName(), currency.getValue()));
						TradistaGUIUtil.applyWarningStyle(cfDiscountCurve);
					}
				}
			}
		});

		currency.getSelectionModel().selectedItemProperty().addListener((_, _, nv) -> {
			// nv is null on first call to refresh.
			if (nv != null) {
				if (pricingParameter.getValue() != null) {
					InterestRateCurve discountCurve = pricingParameter.getValue().getDiscountCurve(nv);
					if (discountCurve != null) {
						cfDiscountCurve.setText(discountCurve.getName());
						TradistaGUIUtil.unapplyWarningStyle(cfDiscountCurve);
					} else {
						cfDiscountCurve.setText(String.format(
								"Pricing Parameters Set '%s' doesn't contain a discount curve for currency %s.",
								pricingParameter.getValue().getName(), nv));
						TradistaGUIUtil.applyWarningStyle(cfDiscountCurve);
					}
				}
			}
		});

		interestsToPayFixed.selectedProperty().addListener((_, _, nv) -> {
			paymentFixedInterestRateLabel.setVisible(nv);
			fixedInterestRate.setVisible(nv);
			paymentReferenceRateIndexLabel.setVisible(!nv);
			paymentReferenceRateIndex.setVisible(!nv);
			paymentReferenceRateIndexTenor.setVisible(!nv);
			paymentReferenceRateIndexTenorLabel.setVisible(!nv);
			paymentSpread.setVisible(!nv);
			paymentSpreadLabel.setVisible(!nv);
			paymentInterestFixing.setVisible(!nv);
			paymentInterestFixingLabel.setVisible(!nv);
		});

		maturityTenor.valueProperty().addListener((_, _, nv) -> {
			if (nv != null) {
				boolean tenorIsSpecified = (!nv.equals(Tenor.NO_TENOR));
				maturityDate.setDisable(tenorIsSpecified);
				if (tenorIsSpecified) {
					if (settlementDate.getValue() != null) {
						try {
							maturityDate.setValue(DateUtil.addTenor(settlementDate.getValue().minusDays(1), nv));
						} catch (TradistaBusinessException _) {
							// Should not appear here.
						}
					} else {
						maturityDate.setValue(null);
					}
				}
			}
		});

		settlementDate.valueProperty().addListener((_, _, nv) -> {
			if (nv != null) {
				boolean tenorIsSpecified = (!maturityTenor.getValue().equals(Tenor.NO_TENOR));
				if (tenorIsSpecified) {
					try {
						maturityDate.setValue(DateUtil.addTenor(nv.minusDays(1), maturityTenor.getValue()));
					} catch (TradistaBusinessException _) {
						// Should not appear here.
					}
				}
			}
		});

		referenceRateIndex.valueProperty().addListener((_, _, nv) -> {
			if (nv != null) {
				receptionInterestFixing.setValue(
						nv.isPrefixed() ? InterestPayment.BEGINNING_OF_PERIOD : InterestPayment.END_OF_PERIOD);
			}
		});

		paymentReferenceRateIndex.valueProperty().addListener((_, _, nv) -> {
			if (nv != null) {
				paymentInterestFixing.setValue(
						nv.isPrefixed() ? InterestPayment.BEGINNING_OF_PERIOD : InterestPayment.END_OF_PERIOD);
			}
		});

		final Callback<DatePicker, DateCell> businessDayCellFactory = _ ->

		new DateCell() {

			SingleCurrencyIRSwapTrade irSwapTrade;

			private boolean isAvailable(LocalDate date) {
				if (irSwapTrade == null) {
					irSwapTrade = SingleCurrencyIRSwapTrade.create();
					irSwapTrade.setCurrency(currency.getValue());
				}

				try {
					return irSwapTradeBusinessDelegate.isBusinessDay(irSwapTrade, date);
				} catch (TradistaBusinessException tbe) {
					tbe.printStackTrace();
				}
				return false;

			}

			@Override
			public void updateItem(LocalDate item, boolean empty) {
				super.updateItem(item, empty);
				if (!isAvailable(item)) {
					setDisable(true);
				}
			}
		};

		settlementDate.setDayCellFactory(businessDayCellFactory);
		maturityDate.setDayCellFactory(businessDayCellFactory);
		selectedQuoteDate.setDayCellFactory(businessDayCellFactory);

		TradistaGUIUtil.fillComboBox(pricerBusinessDelegate.getAllPricingParameters(), pricingParameter);
		TradistaGUIUtil.fillComboBox(legalEntityBusinessDelegate.getAllCounterparties(), counterparty);
		TradistaGUIUtil.fillComboBox(bookBusinessDelegate.getAllBooks(), book);
		TradistaGUIUtil.fillDayCountConventionComboBox(paymentDayCountConvention, receptionDayCountConvention);
		TradistaGUIUtil.fillInterestPaymentComboBox(paymentInterestPayment, receptionInterestPayment,
				paymentInterestFixing, receptionInterestFixing);
		paymentInterestPayment.setValue(InterestPayment.END_OF_PERIOD);
		receptionInterestPayment.setValue(InterestPayment.END_OF_PERIOD);
		TradistaGUIUtil.fillIndexComboBox(paymentReferenceRateIndex, referenceRateIndex);
		TradistaGUIUtil.fillTradeDirectionComboBox(buySell);
		TradistaGUIUtil.fillTenorComboBox(paymentFrequency, receptionFrequency, maturityTenor);
		TradistaGUIUtil.fillTenorComboBox(false, paymentReferenceRateIndexTenor, referenceRateIndexTenor);
	}

	@FXML
	protected void save() {

		boolean isNew = trade == null || trade.getId() == 0;
		String action = isNew ? "Create" : "Update";
		TradistaAlert confirmation = new TradistaAlert(AlertType.CONFIRMATION);
		confirmation.setTitle(action + " Trade");
		confirmation.setHeaderText(action + " Trade");
		confirmation.setContentText("Do you want to " + action.toLowerCase() + " this Trade?");

		Optional<ButtonType> result = confirmation.showAndWait();
		if (result.get() == ButtonType.OK) {
			try {
				checkAmounts();

				buildTrade();

				trade.setId(irSwapTradeBusinessDelegate.saveIRSwapTrade(trade));
				tradeId.setText(String.valueOf(trade.getId()));
				TradistaGUIUtil.updateSaveButtonText(saveButton, false);
				copyButton.setDisable(false);
			} catch (TradistaBusinessException | TradistaTechnicalException te) {
				TradistaAlert alert = new TradistaAlert(AlertType.ERROR, te.getMessage());
				alert.showAndWait();
			}
		}
	}

	@FXML
	protected void copy() {

		TradistaAlert confirmation = new TradistaAlert(AlertType.CONFIRMATION);
		confirmation.setTitle("Copy Trade");
		confirmation.setHeaderText("Copy Trade");
		confirmation.setContentText("Do you want to copy this Trade?");
		long oldTradeId = 0;
		Optional<ButtonType> result = confirmation.showAndWait();
		if (result.get() == ButtonType.OK) {
			try {
				checkAmounts();

				buildTrade();
				oldTradeId = trade.getId();
				trade.setId(0);
				trade.setId(irSwapTradeBusinessDelegate.saveIRSwapTrade(trade));
				tradeId.setText(String.valueOf(trade.getId()));
				TradistaGUIUtil.updateSaveButtonText(saveButton, false);
				copyButton.setDisable(false);
			} catch (TradistaBusinessException | TradistaTechnicalException te) {
				trade.setId(oldTradeId);
				TradistaAlert alert = new TradistaAlert(AlertType.ERROR, te.getMessage());
				alert.showAndWait();
			}
		}
	}

	@FXML
	protected void load() {
		SingleCurrencyIRSwapTrade irSwapTrade;
		long tradeId = 0;
		try {
			try {
				if (!load.getText().isEmpty()) {
					tradeId = Long.parseLong(load.getText());
				} else {
					throw new TradistaBusinessException("Please specify a trade id.");
				}
			} catch (NumberFormatException _) {
				throw new TradistaBusinessException(String.format("The trade id is incorrect: %s", load.getText()));
			}

			irSwapTrade = irSwapTradeBusinessDelegate.getIRSwapTradeById(tradeId);
			if (irSwapTrade == null) {
				throw new TradistaBusinessException(
						String.format("The %s trade %s was not found.", IRSwapTrade.IR_SWAP, load.getText()));
			}
			load(irSwapTrade);
		} catch (TradistaBusinessException | TradistaTechnicalException te) {
			TradistaAlert alert = new TradistaAlert(AlertType.ERROR, te.getMessage());
			alert.showAndWait();
		}
	}

	private void load(SingleCurrencyIRSwapTrade trade) {
		this.trade = trade;
		tradeId.setText(String.valueOf(trade.getId()));
		TradistaGUIUtil.updateSaveButtonText(saveButton, false);
		copyButton.setDisable(false);
		tradeDate.setValue(trade.getTradeDate());
		buySell.setValue(trade.isBuy() ? Trade.Direction.BUY : Trade.Direction.SELL);
		counterparty.setValue(trade.getCounterparty());
		book.setValue(trade.getBook());
		maturityDate.setValue(trade.getMaturityDate());
		if (trade.getMaturityTenor() != null) {
			maturityTenor.setValue(trade.getMaturityTenor());
		}
		currency.setValue(trade.getCurrency());
		if (trade.getPaymentFixedInterestRate() != null) {
			fixedInterestRate.setText(TradistaGUIUtil.formatAmount(trade.getPaymentFixedInterestRate()));
		}
		paymentFrequency.setValue(trade.getPaymentFrequency());
		receptionFrequency.setValue(trade.getReceptionFrequency());
		interestsToPayFixed.setSelected(trade.isInterestsToPayFixed());
		notionalAmount.setText(TradistaGUIUtil.formatAmount(trade.getAmount()));
		paymentDayCountConvention.setValue(trade.getPaymentDayCountConvention());
		paymentReferenceRateIndex.setValue(trade.getPaymentReferenceRateIndex());
		paymentReferenceRateIndexTenor.setValue(trade.getPaymentReferenceRateIndexTenor());
		if (trade.getPaymentSpread() != null) {
			paymentSpread.setText(TradistaGUIUtil.formatAmount(trade.getPaymentSpread()));
		}
		receptionDayCountConvention.setValue(trade.getReceptionDayCountConvention());
		referenceRateIndex.setValue(trade.getReceptionReferenceRateIndex());
		referenceRateIndexTenor.setValue(trade.getReceptionReferenceRateIndexTenor());
		if (trade.getReceptionSpread() != null) {
			receptionSpread.setText(TradistaGUIUtil.formatAmount(trade.getReceptionSpread()));
		}
		settlementDate.setValue(trade.getSettlementDate());
		paymentInterestPayment.setValue(trade.getPaymentInterestPayment());
		receptionInterestPayment.setValue(trade.getReceptionInterestPayment());
		paymentInterestFixing.setValue(trade.getPaymentInterestFixing());
		receptionInterestFixing.setValue(trade.getReceptionInterestFixing());
	}

	@FXML
	protected void generate() {
		try {
			checkAmounts();

			buildTrade();

			List<CashFlow> cashFlows = irSwapPricerBusinessDelegate.generateCashFlows(trade,
					pricingParameter.getValue(), pricingDate.getValue());
			if (cashFlows != null) {
				cashFlowsTable.setItems(
						FXCollections.observableArrayList(CashFlowProperty.toCashFlowPropertyList(cashFlows)));
				generate.setText("Refresh");
			}
		} catch (TradistaBusinessException | TradistaTechnicalException te) {
			TradistaAlert alert = new TradistaAlert(AlertType.ERROR, te.getMessage());
			alert.showAndWait();
		}
	}

	@Override
	@FXML
	public void clear() {
		trade = null;
		tradeId.setText("");
		TradistaGUIUtil.updateSaveButtonText(saveButton, true);
		copyButton.setDisable(true);
		settlementDate.setValue(null);
		notionalAmount.clear();
		maturityDate.setValue(null);
		fixedInterestRate.clear();
		paymentSpread.clear();
		receptionSpread.clear();
	}

	private void buildTrade() {
		if (this.trade == null) {
			trade = SingleCurrencyIRSwapTrade.create();
		}
		try {
			if (!notionalAmount.getText().isEmpty()) {
				trade.setAmount(TradistaGUIUtil.parseAmount(notionalAmount.getText(), "Notional Amount"));
			}
			trade.setCurrency(currency.getValue());
			trade.setPaymentFrequency(paymentFrequency.getValue());
			trade.setReceptionFrequency(receptionFrequency.getValue());
			trade.setInterestsToPayFixed(interestsToPayFixed.isSelected());
			trade.setMaturityDate(maturityDate.getValue());
			trade.setMaturityTenor(maturityTenor.getValue());
			trade.setSettlementDate(settlementDate.getValue());
			trade.setPaymentDayCountConvention(paymentDayCountConvention.getValue());
			if (trade.isInterestsToPayFixed()) {
				if (!fixedInterestRate.getText().isEmpty()) {
					trade.setPaymentFixedInterestRate(
							TradistaGUIUtil.parseAmount(fixedInterestRate.getText(), "Payment Fixed Interest Rate"));
				}
			} else {
				trade.setPaymentReferenceRateIndex(paymentReferenceRateIndex.getValue());
				trade.setPaymentReferenceRateIndexTenor(paymentReferenceRateIndexTenor.getValue());
				if (!paymentSpread.getText().isEmpty()) {
					trade.setPaymentSpread(TradistaGUIUtil.parseAmount(paymentSpread.getText(), "Payment Spread"));
				}
				trade.setPaymentInterestFixing(paymentInterestFixing.getValue());
			}
			trade.setReceptionDayCountConvention(receptionDayCountConvention.getValue());
			trade.setReceptionReferenceRateIndex(referenceRateIndex.getValue());
			trade.setReceptionReferenceRateIndexTenor(referenceRateIndexTenor.getValue());
			if (!receptionSpread.getText().isEmpty()) {
				trade.setReceptionSpread(TradistaGUIUtil.parseAmount(receptionSpread.getText(), "Reception Spread"));
			}
			trade.setBook(book.getValue());
			trade.setBuySell(buySell.getValue().equals(Trade.Direction.BUY));
			trade.setCounterparty(counterparty.getValue());
			trade.setTradeDate(tradeDate.getValue());
			trade.setPaymentInterestPayment(paymentInterestPayment.getValue());
			trade.setReceptionInterestPayment(receptionInterestPayment.getValue());
			trade.setReceptionInterestFixing(receptionInterestFixing.getValue());
		} catch (TradistaBusinessException _) {
			// Should not happen at this stage
		}
	}

	@FXML
	protected void price() {
		try {
			checkAmounts();

			buildTrade();

			result.setText(
					TradistaGUIUtil.formatAmount(pricerBusinessDelegate
							.calculate(trade, pricingParameter.getValue(), pricingCurrency.getValue(),
									pricingDate.getValue(), pricingMeasure.getValue(), pricingMethod.getValue())
							.doubleValue()));

		} catch (TradistaBusinessException | TradistaTechnicalException te) {
			TradistaAlert alert = new TradistaAlert(AlertType.ERROR, te.getMessage());
			alert.showAndWait();
		}
	}

	@Override
	@FXML
	public void refresh() {
		super.refresh();
		TradistaGUIUtil.fillComboBox(pricerBusinessDelegate.getAllPricingParameters(), pricingParameter);
		TradistaGUIUtil.fillCurrencyComboBox(currency, pricingCurrency);
		TradistaGUIUtil.fillComboBox(legalEntityBusinessDelegate.getAllLegalEntities(), counterparty);
		TradistaGUIUtil.fillComboBox(bookBusinessDelegate.getAllBooks(), book);
		TradistaGUIUtil.fillIndexComboBox(paymentReferenceRateIndex, referenceRateIndex);
	}

	@Override
	public void update(TradistaPublisher publisher) {
		super.update(publisher);
		if (publisher instanceof MarketDataPublisher marketDataPublisher) {
			if (!publisher.isError()) {
				Platform.runLater(() -> {
					Set<QuoteValue> quoteValues = marketDataPublisher.getQuoteValues();
					if (quoteValues != null && !quoteValues.isEmpty()) {
						for (QuoteValue qv : quoteValues) {
							if (qv.getQuoteSet().equals(selectedQuoteSet.getValue())) {
								if (qv.getQuote().getName()
										.equals(IRSwapTrade.IR_SWAP + "." + referenceRateIndex.getValue() + "."
												+ referenceRateIndexTenor.getValue() + "%")
										|| qv.getQuote().getName()
												.equals(IRSwapTrade.IR_SWAP + "." + paymentReferenceRateIndex.getValue()
														+ "." + paymentReferenceRateIndexTenor.getValue() + "%")) {
									if (qv.getDate().equals(selectedQuoteDate.getValue())) {
										if (qv.getQuote().getType().equals(QuoteType.EXCHANGE_RATE)) {
											if (IRSwapTradeDefinitionController.this.quoteValues.contains(qv)) {
												IRSwapTradeDefinitionController.this.quoteValues.remove(qv);
											}
											IRSwapTradeDefinitionController.this.quoteValues.add(qv);
										}
									}
								}
							}
						}
					}
					quotesTable.setItems(FXCollections.observableArrayList(
							QuoteProperty.toQuotePropertyList(IRSwapTradeDefinitionController.this.quoteValues)));
				});
			}
		}
	}

	@Override
	public void checkAmounts() throws TradistaBusinessException {
		StringBuilder errMsg = new StringBuilder();
		try {
			TradistaGUIUtil.checkAmount(notionalAmount.getText(), "Notional Amount");
		} catch (TradistaBusinessException | TradistaTechnicalException te) {
			errMsg.append(te.getMessage());
		}

		if (interestsToPayFixed.isSelected()) {
			try {
				TradistaGUIUtil.checkAmount(fixedInterestRate.getText(), "Payment Fixed Interest Rate");
			} catch (TradistaBusinessException | TradistaTechnicalException te) {
				errMsg.append(te.getMessage());
			}
		} else {
			try {
				TradistaGUIUtil.checkAmount(paymentSpread.getText(), "Payment Spread");
			} catch (TradistaBusinessException | TradistaTechnicalException te) {
				errMsg.append(te.getMessage());
			}
		}
		try {
			TradistaGUIUtil.checkAmount(receptionSpread.getText(), "Reception Spread");
		} catch (TradistaBusinessException | TradistaTechnicalException te) {
			errMsg.append(te.getMessage());
		}
		if (!errMsg.isEmpty()) {
			throw new TradistaBusinessException(errMsg.toString());
		}
	}

}