/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.analytics.batch.exportimport.internal.manager;

import com.liferay.analytics.settings.configuration.AnalyticsConfiguration;
import com.liferay.analytics.settings.configuration.AnalyticsConfigurationRegistry;
import com.liferay.oauth2.provider.model.OAuth2Application;
import com.liferay.oauth2.provider.service.OAuth2ApplicationLocalService;
import com.liferay.portal.json.JSONFactoryImpl;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.Base64;
import com.liferay.portal.kernel.util.FastDateFormatFactoryUtil;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.security.key.secret.SecretResolver;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.portal.util.FastDateFormatFactoryImpl;

import java.util.Map;

import org.junit.Assert;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

/**
 * @author Tiago Campêlo
 */
public class AnalyticsBatchExportImportManagerImplTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@BeforeClass
	public static void setUpClass() {
		FastDateFormatFactoryUtil fastDateFormatFactoryUtil =
			new FastDateFormatFactoryUtil();

		fastDateFormatFactoryUtil.setFastDateFormatFactory(
			new FastDateFormatFactoryImpl());
	}

	@Before
	public void setUp() {
		ReflectionTestUtil.setFieldValue(
			_analyticsBatchExportImportManagerImpl,
			"_analyticsConfigurationRegistry", _analyticsConfigurationRegistry);
		ReflectionTestUtil.setFieldValue(
			_analyticsBatchExportImportManagerImpl, "_http", _http);
		ReflectionTestUtil.setFieldValue(
			_analyticsBatchExportImportManagerImpl, "_jsonFactory",
			new JSONFactoryImpl());
		ReflectionTestUtil.setFieldValue(
			_analyticsBatchExportImportManagerImpl,
			"_oAuth2ApplicationLocalService", _oAuth2ApplicationLocalService);
		ReflectionTestUtil.setFieldValue(
			_analyticsBatchExportImportManagerImpl, "_secretResolver",
			_secretResolver);
	}

	@Test
	public void testCheckOAuth2Application() throws Exception {
		AnalyticsConfiguration analyticsConfiguration = Mockito.mock(
			AnalyticsConfiguration.class);

		String liferayAnalyticsFaroBackendSecuritySignature =
			RandomTestUtil.randomString();

		Mockito.when(
			analyticsConfiguration.
				liferayAnalyticsFaroBackendSecuritySignature()
		).thenReturn(
			liferayAnalyticsFaroBackendSecuritySignature
		);

		String token = RandomTestUtil.randomString();

		Mockito.when(
			analyticsConfiguration.token()
		).thenReturn(
			token
		);

		long companyId = RandomTestUtil.randomLong();

		Mockito.when(
			_analyticsConfigurationRegistry.getAnalyticsConfiguration(companyId)
		).thenReturn(
			analyticsConfiguration
		);

		Mockito.when(
			_oAuth2ApplicationLocalService.
				fetchOAuth2ApplicationByExternalReferenceCode(
					"ANALYTICS-CLOUD", companyId)
		).thenReturn(
			Mockito.mock(OAuth2Application.class)
		);

		String faroBackendSecuritySignature = RandomTestUtil.randomString();

		Mockito.when(
			_secretResolver.resolve(
				companyId, liferayAnalyticsFaroBackendSecuritySignature)
		).thenReturn(
			faroBackendSecuritySignature
		);

		Mockito.when(
			_secretResolver.resolve(companyId, token)
		).thenReturn(
			Base64.encode("{}".getBytes())
		);

		ReflectionTestUtil.invoke(
			_analyticsBatchExportImportManagerImpl, "_checkOAuth2Application",
			new Class<?>[] {AnalyticsConfiguration.class, long.class},
			analyticsConfiguration, companyId);

		ArgumentCaptor<Http.Options> optionsArgumentCaptor =
			ArgumentCaptor.forClass(Http.Options.class);

		Mockito.verify(
			_http
		).URLtoString(
			optionsArgumentCaptor.capture()
		);

		Http.Options options = optionsArgumentCaptor.getValue();

		Map<String, String> headers = options.getHeaders();

		Assert.assertEquals(
			faroBackendSecuritySignature,
			headers.get("OSB-Asah-Faro-Backend-Security-Signature"));
	}

	private final AnalyticsBatchExportImportManagerImpl
		_analyticsBatchExportImportManagerImpl =
			new AnalyticsBatchExportImportManagerImpl();
	private final AnalyticsConfigurationRegistry
		_analyticsConfigurationRegistry = Mockito.mock(
			AnalyticsConfigurationRegistry.class);
	private final Http _http = Mockito.mock(Http.class);
	private final OAuth2ApplicationLocalService _oAuth2ApplicationLocalService =
		Mockito.mock(OAuth2ApplicationLocalService.class);
	private final SecretResolver _secretResolver = Mockito.mock(
		SecretResolver.class);

}