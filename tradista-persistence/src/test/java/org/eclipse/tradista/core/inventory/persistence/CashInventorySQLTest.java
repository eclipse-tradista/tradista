package org.eclipse.tradista.core.inventory.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Set;

import org.eclipse.tradista.core.book.model.Book;
import org.eclipse.tradista.core.book.persistence.BookSQL;
import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.common.test.TradistaTestUtil;
import org.eclipse.tradista.core.configuration.service.ConfigurationBusinessDelegate;
import org.eclipse.tradista.core.currency.model.Currency;
import org.eclipse.tradista.core.currency.persistence.CurrencySQL;
import org.eclipse.tradista.core.inventory.model.CashInventory;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;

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

class CashInventorySQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("LEGAL_ENTITY.sql", "BOOK.sql",
			"CALENDAR.sql", "HOLIDAY.sql", "WEEK_END.sql", "CURRENCY.sql", "CASH_INVENTORY.sql").onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				MockedConstruction<ConfigurationBusinessDelegate> mockedConfig = mockConstruction(
						ConfigurationBusinessDelegate.class, (mock, context) -> {
							when(mock.getScale()).thenReturn((short) 2);
							when(mock.getRoundingMode()).thenReturn(RoundingMode.HALF_UP);
						});
				return () -> {
					mockedConfig.close();
					mocked.close();
				};
			});

	private Book book;
	private Currency usd;

	@BeforeEach
	void clearData() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM CASH_INVENTORY", "DELETE FROM CURRENCY",
				"DELETE FROM BOOK", "DELETE FROM LEGAL_ENTITY");
		LegalEntity po = TradistaTestUtil.createProcessingOrg();
		LegalEntitySQL.saveLegalEntity(po);

		book = TradistaTestUtil.createBook(po);
		BookSQL.saveBook(book);

		usd = new Currency("USD");
		usd.setName("US Dollar");
		CurrencySQL.saveCurrency(usd);
	}

	private void seedTwoInventories() {
		LocalDate d1 = LocalDate.of(2026, 6, 1);
		LocalDate d2 = LocalDate.of(2026, 6, 10);

		CashInventory inv1 = new CashInventory(usd, d1, book);
		inv1.setTo(d2.minusDays(1));
		inv1.setAmount(new BigDecimal("1000.556"));

		CashInventory inv2 = new CashInventory(usd, d2, book);
		inv2.setAmount(new BigDecimal("2500.00"));

		CashInventorySQL.save(Set.of(inv1, inv2));
	}

	@Test
	void testSaveAndQueryAllAndOpenPositions() {
		seedTwoInventories();

		Set<CashInventory> all = CashInventorySQL.getCashInventoriesByCurrencyAndBookIds(usd.getId(), book.getId());
		assertNotNull(all);
		assertEquals(2, all.size());

		Set<CashInventory> open = CashInventorySQL.getOpenPositionsFromCashInventoryByCurrencyAndBookIds(usd.getId(),
				book.getId());
		assertNotNull(open);
		assertEquals(1, open.size());
	}

	@Test
	void testQueryBeforeAfterAndAmountByDate() {
		seedTwoInventories();

		CashInventory before = CashInventorySQL.getLastCashInventoryBeforeDateByCurrencyAndBookIds(usd.getId(),
				book.getId(), LocalDate.of(2026, 6, 5));
		assertNotNull(before);
		assertEquals(0, new BigDecimal("1000.56").compareTo(before.getAmount()));

		CashInventory after = CashInventorySQL.getFirstCashInventoryAfterDateByCurrencyAndBookIds(usd.getId(),
				book.getId(), LocalDate.of(2026, 6, 5));
		assertNotNull(after);
		assertEquals(0, new BigDecimal("2500.00").compareTo(after.getAmount()));

		BigDecimal amt = CashInventorySQL.getAmountByDateCurrencyAndBookIds(usd.getId(), book.getId(),
				LocalDate.of(2026, 6, 15));
		assertEquals(0, new BigDecimal("2500.00").compareTo(amt));
	}

	@Test
	void testFilteredQueriesAndRemove() {
		seedTwoInventories();
		LocalDate d1 = LocalDate.of(2026, 6, 1);
		LocalDate d2 = LocalDate.of(2026, 6, 10);

		assertEquals(2, CashInventorySQL.getCashInventories(d1, d2, usd.getId(), book.getId(), false).size());
		assertEquals(2, CashInventorySQL.getCashInventoriesBeforeDateByCurrencyAndBookIds(usd.getId(), book.getId(), d2)
				.size());

		Set<CashInventory> all = CashInventorySQL.getCashInventoriesByCurrencyAndBookIds(usd.getId(), book.getId());
		Set<Long> ids = all.stream().map(CashInventory::getId).collect(java.util.stream.Collectors.toSet());
		CashInventorySQL.remove(ids);
		assertNull(CashInventorySQL.getCashInventoriesByCurrencyAndBookIds(usd.getId(), book.getId()));
	}

}