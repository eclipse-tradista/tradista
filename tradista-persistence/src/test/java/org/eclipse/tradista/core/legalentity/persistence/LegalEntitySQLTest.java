package org.eclipse.tradista.core.legalentity.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import java.time.ZoneId;
import java.util.Set;

import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.legalentity.model.LegalEntity;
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

class LegalEntitySQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("LEGAL_ENTITY.sql").onSetup(ds -> {
		MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
		mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
		mocked.when(TradistaDB::getDataSource).thenReturn(ds);
		return mocked;
	});

	@Test
	void testLegalEntityCRUDAndLikeFilter() {
		LegalEntity le = new LegalEntity("BNP");
		le.setLongName("BNP Paribas");
		le.setRole(LegalEntity.Role.COUNTERPARTY);
		le.setTimeZone(ZoneId.of("Europe/Paris"));
		le.setDescription("Test bank");

		long id = LegalEntitySQL.saveLegalEntity(le);
		assertTrue(id > 0);

		LegalEntity byId = LegalEntitySQL.getLegalEntityById(id);
		assertNotNull(byId);
		assertEquals("BNP Paribas", byId.getLongName());

		Set<LegalEntity> matched = LegalEntitySQL.getLegalEntitiesByShortNameAndRole("BN%",
				LegalEntity.Role.COUNTERPARTY);
		assertNotNull(matched);
		assertEquals(1, matched.size());

		le.setDescription("Updated");
		LegalEntitySQL.saveLegalEntity(le);
		assertEquals("Updated", LegalEntitySQL.getLegalEntityByShortName("BNP").getDescription());
	}

}