package org.eclipse.tradista.security.repo.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mockStatic;

import java.sql.Connection;

import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.common.test.TradistaTestUtil;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
import org.eclipse.tradista.core.legalentity.persistence.LegalEntitySQL;
import org.eclipse.tradista.core.marketdata.model.QuoteSet;
import org.eclipse.tradista.core.marketdata.persistence.QuoteSetSQL;
import org.eclipse.tradista.security.gcrepo.persistence.AllocationConfigurationSQL;
import org.eclipse.tradista.security.repo.model.AllocationConfiguration;
import org.eclipse.tradista.security.repo.model.ProcessingOrgDefaultsCollateralManagementModule;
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

class ProcessingOrgDefaultsCollateralManagementSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension
			.withScripts("LEGAL_ENTITY.sql", "BOOK.sql", "QUOTE_SET.sql", "ALLOCATION_CONFIGURATION.sql",
					"ALLOCATION_CONFIGURATION_BOOK.sql", "PROCESSING_ORG_DEFAULTS_COLLATERAL_MANAGEMENT.sql")
			.onSetup(ds -> {
				MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
				mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
				mocked.when(TradistaDB::getDataSource).thenReturn(ds);
				return mocked;
			});

	private long poId;
	private QuoteSet qs;
	private AllocationConfiguration allocConfig;

	@BeforeEach
	void setUp() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(),
				"DELETE FROM PROCESSING_ORG_DEFAULTS_COLLATERAL_MANAGEMENT",
				"DELETE FROM ALLOCATION_CONFIGURATION_BOOK", "DELETE FROM ALLOCATION_CONFIGURATION",
				"DELETE FROM QUOTE_SET", "DELETE FROM BOOK", "DELETE FROM LEGAL_ENTITY");
		LegalEntity po = TradistaTestUtil.createProcessingOrg();
		poId = LegalEntitySQL.saveLegalEntity(po);

		qs = new QuoteSet("QS_CM", po);
		QuoteSetSQL.saveQuoteSet(qs);

		allocConfig = new AllocationConfiguration("AC_CM", po);
		AllocationConfigurationSQL.saveAllocationConfiguration(allocConfig);
	}

	@Test
	void testSaveAndGetModule() throws Exception {
		ProcessingOrgDefaultsCollateralManagementModule module = new ProcessingOrgDefaultsCollateralManagementModule();
		module.setQuoteSet(qs);
		module.setAllocationConfiguration(allocConfig);

		try (Connection con = TradistaDB.getConnection()) {
			ProcessingOrgDefaultsCollateralManagementSQL.saveProcessingOrgDefaultsModule(con, module, poId);
			ProcessingOrgDefaultsCollateralManagementModule loaded = ProcessingOrgDefaultsCollateralManagementSQL
					.getProcessingOrgDefaultsModuleByPoId(con, poId);
			assertNotNull(loaded);
			assertNotNull(loaded.getQuoteSet());
			assertEquals("QS_CM", loaded.getQuoteSet().getName());
			assertNotNull(loaded.getAllocationConfiguration());
			assertEquals("AC_CM", loaded.getAllocationConfiguration().getName());
		}
	}

	@Test
	void testGetModuleWhenNotPersisted() throws Exception {
		try (Connection con = TradistaDB.getConnection()) {
			ProcessingOrgDefaultsCollateralManagementModule loaded = ProcessingOrgDefaultsCollateralManagementSQL
					.getProcessingOrgDefaultsModuleByPoId(con, poId);
			assertNotNull(loaded);
			assertNull(loaded.getQuoteSet());
			assertNull(loaded.getAllocationConfiguration());
		}
	}

}