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
import org.eclipse.tradista.core.configuration.service.ConfigurationBusinessDelegate;
import org.eclipse.tradista.core.currency.model.Currency;
import org.eclipse.tradista.core.currency.persistence.CurrencySQL;
import org.eclipse.tradista.core.inventory.model.CashInventory;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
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

	@Test
	void testCashInventoryCRUDAndQueries() {
		LegalEntity po = new LegalEntity("PO_CASH");
		po.setLongName("PO Cash");
		po.setRole(LegalEntity.Role.PROCESSING_ORG);
		LegalEntitySQL.saveLegalEntity(po);

		Book book = new Book("CASH_BOOK", po);
		long bookId = BookSQL.saveBook(book);

		Currency usd = new Currency("USD");
		usd.setName("US Dollar");
		long ccyId = CurrencySQL.saveCurrency(usd);

		LocalDate d1 = LocalDate.of(2026, 6, 1);
		LocalDate d2 = LocalDate.of(2026, 6, 10);

		CashInventory inv1 = new CashInventory(usd, d1, book);
		inv1.setTo(d2.minusDays(1));
		inv1.setAmount(new BigDecimal("1000.556"));

		CashInventory inv2 = new CashInventory(usd, d2, book);
		inv2.setAmount(new BigDecimal("2500.00"));

		CashInventorySQL.save(Set.of(inv1, inv2));

		Set<CashInventory> all = CashInventorySQL.getCashInventoriesByCurrencyAndBookIds(ccyId, bookId);
		assertNotNull(all);
		assertEquals(2, all.size());

		Set<CashInventory> open = CashInventorySQL.getOpenPositionsFromCashInventoryByCurrencyAndBookIds(ccyId, bookId);
		assertNotNull(open);
		assertEquals(1, open.size());

		CashInventory before = CashInventorySQL.getLastCashInventoryBeforeDateByCurrencyAndBookIds(ccyId, bookId,
				LocalDate.of(2026, 6, 5));
		assertNotNull(before);
		assertEquals(0, new BigDecimal("1000.56").compareTo(before.getAmount()));

		CashInventory after = CashInventorySQL.getFirstCashInventoryAfterDateByCurrencyAndBookIds(ccyId, bookId,
				LocalDate.of(2026, 6, 5));
		assertNotNull(after);
		assertEquals(0, new BigDecimal("2500.00").compareTo(after.getAmount()));

		BigDecimal amt = CashInventorySQL.getAmountByDateCurrencyAndBookIds(ccyId, bookId, LocalDate.of(2026, 6, 15));
		assertEquals(0, new BigDecimal("2500.00").compareTo(amt));

		Set<CashInventory> filtered = CashInventorySQL.getCashInventories(d1, d2, ccyId, bookId, false);
		assertEquals(2, filtered.size());

		Set<CashInventory> beforeList = CashInventorySQL.getCashInventoriesBeforeDateByCurrencyAndBookIds(ccyId, bookId,
				d2);
		assertEquals(2, beforeList.size());

		CashInventorySQL.remove(Set.of(before.getId(), after.getId()));
		assertNull(CashInventorySQL.getCashInventoriesByCurrencyAndBookIds(ccyId, bookId));
	}

}