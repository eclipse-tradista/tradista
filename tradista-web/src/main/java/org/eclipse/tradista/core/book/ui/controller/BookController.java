package org.eclipse.tradista.core.book.ui.controller;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.eclipse.tradista.ai.analysis.service.BookAnalysisBusinessDelegate;
import org.eclipse.tradista.core.book.model.Book;
import org.eclipse.tradista.core.book.service.BookBusinessDelegate;
import org.eclipse.tradista.core.common.exception.TradistaBusinessException;
import org.eclipse.tradista.core.common.exception.TradistaTechnicalException;
import org.eclipse.tradista.core.common.ui.util.ColorUtil;

import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import software.xdev.chartjs.model.charts.DoughnutChart;
import software.xdev.chartjs.model.color.RGBAColor;
import software.xdev.chartjs.model.data.DoughnutData;
import software.xdev.chartjs.model.dataset.DoughnutDataset;
import software.xdev.chartjs.model.options.DoughnutOptions;

/********************************************************************************
 * Copyright (c) 2022 Olivier Asuncion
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

@Named
@ViewScoped
public class BookController implements Serializable {

	private static final long serialVersionUID = -7107650532883558795L;

	private static final String BOOK_MSG = "bookMsg";

	private String productDonutModel;

	private String cashDonutModel;

	@Inject
	private BookBusinessDelegate bookBusinessDelegate;

	@Inject
	private BookAnalysisBusinessDelegate bookAnalysisBusinessDelegate;

	private Book book;

	private String analysisResult;

	@PostConstruct
	public void init() throws TradistaBusinessException {
		loadBook();
	}

	public String getProductDonutModel() {
		return productDonutModel;
	}

	public void setProductDonutModel(String productDonutModel) {
		this.productDonutModel = productDonutModel;
	}

	public String getCashDonutModel() {
		return cashDonutModel;
	}

	public void setCashDonutModel(String cashDonutModel) {
		this.cashDonutModel = cashDonutModel;
	}

	public Book getBook() {
		return book;
	}

	public void setBook(Book book) {
		this.book = book;
	}

	public String getAnalysisResult() {
		return analysisResult;
	}

	public void setAnalysisResult(String analysisResult) {
		this.analysisResult = analysisResult;
	}

	public void loadBook() throws TradistaBusinessException {
		try {
			refresh(bookBusinessDelegate.getBookByNameAndPoId("Demo Book", 2));
		} catch (TradistaBusinessException | TradistaTechnicalException te) {
			FacesContext.getCurrentInstance().addMessage(BOOK_MSG,
					new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", te.getMessage()));
		}
	}

	public void refresh(Book book) {
		this.book = book;
		Map<String, Map<String, BigDecimal>> bookContent = null;

		List<Number> productValues = new ArrayList<>();
		List<Number> currencyValues = new ArrayList<>();

		List<RGBAColor> blueColors = new ArrayList<>();
		blueColors.addAll(ColorUtil.getBlueColorsList());

		List<RGBAColor> redColors = new ArrayList<>();
		redColors.addAll(ColorUtil.getRedColorsList());

		List<String> productLabels = new ArrayList<>();
		List<String> currencyLabels = new ArrayList<>();

		try {
			bookContent = bookBusinessDelegate.getBookContent(book.getId());
		} catch (TradistaBusinessException | TradistaTechnicalException te) {
			FacesContext.getCurrentInstance().addMessage(BOOK_MSG,
					new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", te.getMessage()));
		}

		if (bookContent != null && !bookContent.isEmpty()) {
			Map<String, BigDecimal> products = bookContent.get("Product");
			if (products != null && !products.isEmpty()) {
				for (Map.Entry<String, BigDecimal> entry : products.entrySet()) {
					productLabels.add(entry.getKey());
					productValues.add(entry.getValue().doubleValue());
				}
			}
			Map<String, BigDecimal> currencies = bookContent.get("Currency");
			if (currencies != null && !currencies.isEmpty()) {
				for (Map.Entry<String, BigDecimal> entry : currencies.entrySet()) {
					currencyLabels.add(entry.getKey());
					currencyValues.add(entry.getValue().doubleValue());
				}
			}
		}

		cashDonutModel = new DoughnutChart()
				.setData(new DoughnutData()
						.addDataset(new DoughnutDataset().setData(currencyValues)
								.addBackgroundColors((Object[]) redColors.toArray(new RGBAColor[0])))
						.setLabels(currencyLabels))
				.setOptions(new DoughnutOptions().setMaintainAspectRatio(Boolean.FALSE)).toJson();

		productDonutModel = new DoughnutChart()
				.setData(new DoughnutData()
						.addDataset(new DoughnutDataset().setData(productValues)
								.addBackgroundColors((Object[]) blueColors.toArray(new RGBAColor[0])))
						.setLabels(productLabels))
				.setOptions(new DoughnutOptions().setMaintainAspectRatio(Boolean.FALSE)).toJson();
	}

	public void analyseBook() {
		try {
			if (book != null) {
				analysisResult = bookAnalysisBusinessDelegate.analyseBook(book);
			} else {
				analysisResult = "No book selected.";
			}
		} catch (TradistaBusinessException | TradistaTechnicalException te) {
			FacesContext.getCurrentInstance().validationFailed();
			FacesContext.getCurrentInstance().addMessage(BOOK_MSG,
					new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", te.getMessage()));
		}
	}

}