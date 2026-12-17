package org.eclipse.tradista.core.marketdata.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.core.marketdata.model.QuoteSet;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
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

class QuoteSetSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension
			.withScripts("LEGAL_ENTITY.sql", "QUOTE_SET.sql", "QUOTE.sql", "QUOTE_VALUE.sql").onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	private LegalEntity po;

	@BeforeEach
	void clearData() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM QUOTE_VALUE", "DELETE FROM QUOTE_SET",
				"DELETE FROM LEGAL_ENTITY");
		po = new LegalEntity("PO_QS");
		po.setLongName("PO QuoteSet");
		po.setRole(LegalEntity.Role.PROCESSING_ORG);
		LegalEntitySQL.saveLegalEntity(po);
	}

	@Test
	void testSaveAndQueryQuoteSet() {
		QuoteSet qs = new QuoteSet("EOD_QS", po);
		long qsId = QuoteSetSQL.saveQuoteSet(qs);
		assertTrue(qsId > 0);

		QuoteSet byId = QuoteSetSQL.getQuoteSetById(qsId);
		assertNotNull(byId);
		assertEquals("EOD_QS", byId.getName());
		assertNotNull(QuoteSetSQL.getQuoteSetByName("EOD_QS"));
		assertNotNull(QuoteSetSQL.getQuoteSetByNameAndPo("EOD_QS", po.getId()));
		assertEquals(1, QuoteSetSQL.getAllQuoteSets().size());
		assertEquals(1, QuoteSetSQL.getQuoteSetsByPoId(po.getId()).size());
	}

	@Test
	void testUpdateAndDeleteQuoteSet() {
		QuoteSet qs = new QuoteSet("EOD_QS", po);
		long qsId = QuoteSetSQL.saveQuoteSet(qs);

		QuoteSet updated = new QuoteSet("EOD_QS_UPDATED", po);
		updated.setId(qsId);
		QuoteSetSQL.saveQuoteSet(updated);
		assertEquals("EOD_QS_UPDATED", QuoteSetSQL.getQuoteSetById(qsId).getName());

		assertTrue(QuoteSetSQL.deleteQuoteSet(qsId));
		assertNull(QuoteSetSQL.getQuoteSetById(qsId));
	}

}