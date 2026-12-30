package org.eclipse.tradista.core.currency.ui.controller;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;
import org.eclipse.tradista.core.calendar.model.BlankCalendar;
import org.eclipse.tradista.core.calendar.model.Calendar;
import org.eclipse.tradista.core.calendar.service.CalendarBusinessDelegate;
import org.eclipse.tradista.core.common.exception.TradistaBusinessException;
import org.eclipse.tradista.core.common.exception.TradistaTechnicalException;
import org.eclipse.tradista.core.common.ui.controller.TradistaControllerAdapter;
import org.eclipse.tradista.core.common.ui.util.TradistaGUIUtil;
import org.eclipse.tradista.core.common.ui.view.TradistaAlert;
import org.eclipse.tradista.core.common.ui.view.TradistaTextInputDialog;
import org.eclipse.tradista.core.currency.model.Currency;
import org.eclipse.tradista.core.currency.service.CurrencyBusinessDelegate;

import javafx.fxml.FXML;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

/********************************************************************************
 * Copyright (c) 2014 Olivier Asuncion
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

public class CurrenciesController extends TradistaControllerAdapter {

	@FXML
	private TextField isoCode;

	@FXML
	private Label isoCodeLabel;

	@FXML
	private Button saveButton;

	@FXML
	private TextField name;

	@FXML
	private TextField fixingDateOffset;

	@FXML
	private CheckBox nonDeliverable;

	@FXML
	private Label fixingDateOffsetLabel;

	private CurrencyBusinessDelegate currencyBusinessDelegate;

	private CalendarBusinessDelegate calendarBusinessDelegate;

	@FXML
	private ComboBox<Calendar> calendar;

	@FXML
	private ComboBox<Currency> load;

	private Currency currency;

	// This method is called by the FXMLLoader when initialization is complete
	public void initialize() {
		calendarBusinessDelegate = new CalendarBusinessDelegate();
		currencyBusinessDelegate = new CurrencyBusinessDelegate();
		fixingDateOffset.visibleProperty().bind(nonDeliverable.selectedProperty());
		fixingDateOffsetLabel.visibleProperty().bind(nonDeliverable.selectedProperty());
		TradistaGUIUtil.fillComboBox(calendarBusinessDelegate.getAllCalendars(), calendar);
		calendar.getItems().add(0, BlankCalendar.getInstance());
		calendar.getSelectionModel().selectFirst();
		TradistaGUIUtil.fillComboBox(currencyBusinessDelegate.getAllCurrencies(), load);
	}

	@Override
	public void checkAmounts() throws TradistaBusinessException {
		if (fixingDateOffset.getText().isEmpty() && nonDeliverable.isSelected()) {
			throw new TradistaBusinessException(
					"The fixing date offset cannot be empty when the currency is non deliverable.");
		}
		if (!fixingDateOffset.getText().isEmpty()) {
			try {
				Integer.parseInt(fixingDateOffset.getText());
			} catch (NumberFormatException _) {
				throw new TradistaBusinessException(
						String.format("The fixing date offset (%s) is not correct.", fixingDateOffset.getText()));
			}
		}
	}

	@FXML
	protected void save() {
		boolean isNew = isoCode.isVisible();
		String action = isNew ? "Create" : "Update";
		TradistaAlert confirmation = new TradistaAlert(AlertType.CONFIRMATION);
		confirmation.setTitle(action + " Currency");
		confirmation.setHeaderText(action + " Currency");
		confirmation.setContentText("Do you want to " + action.toLowerCase() + " this Currency?");

		Optional<ButtonType> result = confirmation.showAndWait();
		if (result.isPresent() && result.get() == ButtonType.OK) {
			try {
				checkAmounts();

				if (isoCode.isVisible()) {
					currency = new Currency(isoCode.getText());
					isoCodeLabel.setText(isoCode.getText());
				}
				if (calendar.getValue() != null && !calendar.getValue().equals(BlankCalendar.getInstance())) {
					currency.setCalendar(calendar.getValue());
				} else {
					currency.setCalendar(null);
				}
				currency.setName(name.getText());
				if (nonDeliverable.isSelected()) {
					currency.setNonDeliverable(true);
					currency.setFixingDateOffset(Integer.parseInt(fixingDateOffset.getText()));
				} else {
					currency.setNonDeliverable(false);
				}
				currency.setId(currencyBusinessDelegate.saveCurrency(currency));
				isoCode.setVisible(false);
				isoCodeLabel.setVisible(true);
				TradistaGUIUtil.updateSaveButtonText(saveButton, false);
			} catch (TradistaBusinessException | TradistaTechnicalException te) {
				TradistaAlert alert = new TradistaAlert(AlertType.ERROR, te.getMessage());
				alert.showAndWait();
			}
		}
	}

	@FXML
	protected void copy() {
		try {
			TradistaTextInputDialog dialog = new TradistaTextInputDialog();
			dialog.setTitle("Currency Copy");
			dialog.setHeaderText("Do you want to copy this Currency ?");
			dialog.setContentText("Please enter the ISO code of the new Currency:");
			Optional<String> result = dialog.showAndWait();
			if (result.isPresent()) {
				checkAmounts();
				Currency copyCurrency = new Currency(result.get());
				if (calendar.getValue() != null && !calendar.getValue().equals(BlankCalendar.getInstance())) {
					copyCurrency.setCalendar(calendar.getValue());
				}
				copyCurrency.setName(name.getText());
				if (nonDeliverable.isSelected()) {
					copyCurrency.setNonDeliverable(true);
					copyCurrency.setFixingDateOffset(Integer.parseInt(fixingDateOffset.getText()));
				} else {
					copyCurrency.setNonDeliverable(false);
				}
				copyCurrency.setId(currencyBusinessDelegate.saveCurrency(copyCurrency));
				currency = copyCurrency;
				isoCode.setVisible(false);
				isoCodeLabel.setVisible(true);
				isoCodeLabel.setText(currency.getIsoCode());
				TradistaGUIUtil.updateSaveButtonText(saveButton, false);
			}
		} catch (TradistaBusinessException | TradistaTechnicalException te) {
			TradistaAlert alert = new TradistaAlert(AlertType.ERROR, te.getMessage());
			alert.showAndWait();
		}
	}

	@FXML
	protected void load() {
		Currency currency = null;
		String currencyIsoCode = null;
		try {

			if (load.getValue() != null) {
				currencyIsoCode = load.getValue().getIsoCode();
			} else {
				throw new TradistaBusinessException("Please specify an ISO code.");
			}

			currency = currencyBusinessDelegate.getCurrencyByIsoCode(currencyIsoCode);

			if (currency == null) {
				throw new TradistaBusinessException(
						String.format("The currency %s doesn't exist in the system.", load.getValue().getIsoCode()));
			}

			load(currency);
		} catch (TradistaBusinessException | TradistaTechnicalException te) {
			TradistaAlert alert = new TradistaAlert(AlertType.ERROR, te.getMessage());
			alert.showAndWait();
		}
	}

	private void load(Currency currency) {
		this.currency = currency;
		if (currency.getCalendar() != null) {
			calendar.setValue(currency.getCalendar());
		} else {
			calendar.setValue(BlankCalendar.getInstance());
		}
		fixingDateOffset.setText(Integer.toString(currency.getFixingDateOffset()));
		isoCode.setText(currency.getIsoCode());
		name.setText(currency.getName());
		nonDeliverable.setSelected(currency.isNonDeliverable());
		isoCode.setVisible(false);
		isoCodeLabel.setText(currency.getIsoCode());
		isoCodeLabel.setVisible(true);
		TradistaGUIUtil.updateSaveButtonText(saveButton, false);
	}

	@Override
	@FXML
	public void clear() {
		currency = null;
		isoCode.clear();
		isoCodeLabel.setText(StringUtils.EMPTY);
		isoCode.setVisible(true);
		isoCodeLabel.setVisible(false);
		name.clear();
		TradistaGUIUtil.updateSaveButtonText(saveButton, true);
		fixingDateOffset.setText("-2");
	}

	@Override
	@FXML
	public void refresh() {
		List<Calendar> calendars = new ArrayList<Calendar>();
		calendars.add(BlankCalendar.getInstance());
		calendars.addAll(calendarBusinessDelegate.getAllCalendars());
		TradistaGUIUtil.fillComboBox(calendars, calendar);
		TradistaGUIUtil.fillComboBox(currencyBusinessDelegate.getAllCurrencies(), load);
	}

}