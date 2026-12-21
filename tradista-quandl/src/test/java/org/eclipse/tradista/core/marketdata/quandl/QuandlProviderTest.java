package org.eclipse.tradista.core.marketdata.quandl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.tradista.core.common.exception.TradistaTechnicalException;
import org.eclipse.tradista.core.marketdata.model.FeedConfig;
import org.eclipse.tradista.core.marketdata.model.FeedType;
import org.eclipse.tradista.core.marketdata.model.Quote;
import org.eclipse.tradista.core.marketdata.model.QuoteType;
import org.eclipse.tradista.core.marketdata.model.QuoteValue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.jimmoores.quandl.HeaderDefinition;
import com.jimmoores.quandl.QuandlSession;
import com.jimmoores.quandl.Row;
import com.jimmoores.quandl.SessionOptions;
import com.jimmoores.quandl.TabularResult;
import com.jimmoores.quandl.util.QuandlRuntimeException;
import com.jimmoores.quandl.util.RESTDataProvider;

/********************************************************************************
 * Copyright (c) 2026 Olivier Asuncion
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

@ExtendWith(MockitoExtension.class)
class QuandlProviderTest {

	@Mock
	private RESTDataProvider restDataProvider;

	@Test
	void testInitInitializesSession() {
		QuandlProvider provider = new QuandlProvider();
		provider.init();
		assertNotNull(provider.session);
	}

	@Test
	void testGetQuoteValuesMapsFields() {
		QuandlProvider provider = new QuandlProvider();
		provider.session = QuandlSession
				.create(SessionOptions.Builder.withoutAuthToken().withRESTDataProvider(restDataProvider).build());

		HeaderDefinition headers = HeaderDefinition.of("Date", "Close", "Open");
		Row row = Row.of(headers, new String[] { "2026-12-21", "105.5", "101.25" });
		TabularResult tabularResult = TabularResult.of(headers, List.of(row));
		when(restDataProvider.getTabularResponse(any())).thenReturn(tabularResult);

		FeedConfig feedConfig = new FeedConfig("QuandlFeed", FeedType.QUANDL, null);
		Quote quote = new Quote("AAPL", QuoteType.EQUITY_PRICE);
		feedConfig.putAddress("WIKI/AAPL", quote);

		Map<String, String> fieldMapping = new HashMap<>();
		fieldMapping.put(QuoteValue.CLOSE, "Close");
		fieldMapping.put(QuoteValue.OPEN, "Open");
		Map<String, Map<String, String>> fieldsMapping = new HashMap<>();
		fieldsMapping.put("WIKI/AAPL", fieldMapping);
		feedConfig.setFieldsMapping(fieldsMapping);

		List<QuoteValue> quoteValues = provider.getQuoteValues(feedConfig, Map.of());

		assertEquals(2, quoteValues.size());
		assertEquals(0, BigDecimal.valueOf(105.5).compareTo(quoteValues.get(0).getClose()));
		assertEquals(0, BigDecimal.valueOf(101.25).compareTo(quoteValues.get(1).getOpen()));
	}

	@Test
	void testGetQuoteValuesThrowsTradistaTechnicalExceptionOnQuandlError() {
		QuandlProvider provider = new QuandlProvider();
		provider.session = QuandlSession
				.create(SessionOptions.Builder.withoutAuthToken().withRESTDataProvider(restDataProvider).build());

		when(restDataProvider.getTabularResponse(any())).thenThrow(new QuandlRuntimeException("API error"));

		FeedConfig feedConfig = new FeedConfig("QuandlFeed", FeedType.QUANDL, null);
		feedConfig.putAddress("WIKI/AAPL", new Quote("AAPL", QuoteType.EQUITY_PRICE));
		Map<String, Map<String, String>> fieldsMapping = new HashMap<>();
		fieldsMapping.put("WIKI/AAPL", new HashMap<>(Map.of(QuoteValue.CLOSE, "Close")));
		feedConfig.setFieldsMapping(fieldsMapping);

		TradistaTechnicalException ex = assertThrows(TradistaTechnicalException.class,
				() -> provider.getQuoteValues(feedConfig, Map.of()));
		assertEquals("API error", ex.getMessage());
	}
}