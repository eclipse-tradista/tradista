package org.eclipse.tradista.core.error.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mockStatic;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

import org.eclipse.tradista.core.common.persistence.db.TradistaDB;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBExtension;
import org.eclipse.tradista.core.common.persistence.test.TradistaDBTestHelper;
import org.eclipse.tradista.core.error.model.Error.Status;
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

class ErrorSQLTest {

	@RegisterExtension
	static final TradistaDBExtension DB = TradistaDBExtension.withScripts("ERROR.sql").onSetup(ds -> {
		MockedStatic<TradistaDB> mocked = mockStatic(TradistaDB.class);
		mocked.when(TradistaDB::getConnection).thenAnswer(inv -> ds.getConnection());
		mocked.when(TradistaDB::getDataSource).thenReturn(ds);
		return mocked;
	});

	@BeforeEach
	void clearData() throws Exception {
		TradistaDBTestHelper.executeStatements(DB.getDataSource(), "DELETE FROM ERROR");
	}

	private long insertError(String type, Status status, String message, LocalDateTime errorDate) throws Exception {
		try (Connection con = DB.getDataSource().getConnection();
				PreparedStatement stmt = con.prepareStatement(
						"INSERT INTO ERROR (TYPE, STATUS, MESSAGE, ERROR_DATE) VALUES (?, ?, ?, ?)",
						Statement.RETURN_GENERATED_KEYS)) {
			stmt.setString(1, type);
			stmt.setString(2, status.name());
			stmt.setString(3, message);
			stmt.setTimestamp(4, Timestamp.valueOf(errorDate));
			stmt.executeUpdate();
			try (ResultSet rs = stmt.getGeneratedKeys()) {
				rs.next();
				return rs.getLong(1);
			}
		}
	}

	@Test
	void testGetErrorIdsByTypeStatusAndDateRange() throws Exception {
		long id1 = insertError("FixingError", Status.UNSOLVED, "Missing fixing", LocalDateTime.of(2026, 6, 15, 9, 0));
		insertError("ImportError", Status.SOLVED, "Resolved import", LocalDateTime.of(2026, 6, 16, 9, 0));

		Set<Long> fixingIds = ErrorSQL.getErrorIds("FixingError", Status.UNSOLVED, LocalDate.of(2026, 6, 15),
				LocalDate.of(2026, 6, 15));
		assertNotNull(fixingIds);
		assertEquals(Set.of(id1), fixingIds);
	}

	@Test
	void testDeleteErrorsByIds() throws Exception {
		long id = insertError("ImportError", Status.SOLVED, "Resolved import", LocalDateTime.of(2026, 6, 16, 9, 0));

		Set<Long> importIds = ErrorSQL.getErrorIds("ImportError", Status.SOLVED, null, null);
		assertEquals(Set.of(id), importIds);
		ErrorSQL.deleteErrors(importIds);
		assertNull(ErrorSQL.getErrorIds("ImportError", Status.SOLVED, null, null));
	}

}