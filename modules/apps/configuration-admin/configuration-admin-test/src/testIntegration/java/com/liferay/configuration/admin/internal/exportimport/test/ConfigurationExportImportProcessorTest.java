/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.configuration.admin.internal.exportimport.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.configuration.admin.exportimport.ConfigurationExportImportProcessor;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HashMapDictionary;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.Dictionary;
import java.util.Map;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Drew Brokke
 */
@RunWith(Arquillian.class)
public class ConfigurationExportImportProcessorTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_company = _companyLocalService.getCompany(
			TestPropsValues.getCompanyId());

		_group = GroupTestUtil.addGroup();
	}

	@Test
	public void testPrepareForExport() throws Exception {
		String pid = RandomTestUtil.randomString();

		Dictionary<String, Object> dictionary = new HashMapDictionary<>();

		Assert.assertFalse(
			_configurationExportImportProcessor.prepareForExport(
				pid, dictionary));

		dictionary = HashMapDictionaryBuilder.<String, Object>put(
			"companyId", _company.getCompanyId()
		).build();

		Assert.assertTrue(
			_configurationExportImportProcessor.prepareForExport(
				pid, dictionary));

		_assertEquals(
			dictionary,
			HashMapBuilder.<String, Object>put(
				"companyWebId", _company.getWebId()
			).build());

		dictionary = HashMapDictionaryBuilder.<String, Object>put(
			"companyId", _company.getCompanyId()
		).put(
			"groupId", _group.getGroupId()
		).build();

		Assert.assertTrue(
			_configurationExportImportProcessor.prepareForExport(
				pid, dictionary));

		_assertEquals(
			dictionary,
			HashMapBuilder.<String, Object>put(
				"companyWebId", _company.getWebId()
			).put(
				"groupExternalReferenceCode", _group.getExternalReferenceCode()
			).build());

		dictionary = HashMapDictionaryBuilder.<String, Object>put(
			"groupId", _group.getGroupId()
		).build();

		Assert.assertTrue(
			_configurationExportImportProcessor.prepareForExport(
				pid, dictionary));

		_assertEquals(
			dictionary,
			HashMapBuilder.<String, Object>put(
				"companyWebId", _company.getWebId()
			).put(
				"groupExternalReferenceCode", _group.getExternalReferenceCode()
			).build());
	}

	@Test
	public void testPrepareForImport() throws Exception {
		String pid = RandomTestUtil.randomString();

		Dictionary<String, Object> dictionary = new HashMapDictionary<>();

		Assert.assertFalse(
			_configurationExportImportProcessor.prepareForImport(
				pid, dictionary));

		dictionary = HashMapDictionaryBuilder.<String, Object>put(
			"companyWebId", _company.getWebId()
		).build();

		Assert.assertTrue(
			_configurationExportImportProcessor.prepareForImport(
				pid, dictionary));

		_assertEquals(
			dictionary,
			HashMapBuilder.<String, Object>put(
				"companyId", _company.getCompanyId()
			).build());

		dictionary = HashMapDictionaryBuilder.<String, Object>put(
			"groupId", _group.getGroupId()
		).build();

		_configurationExportImportProcessor.prepareForExport(pid, dictionary);

		_group.setGroupKey(RandomTestUtil.randomString());

		_group = _groupLocalService.updateGroup(_group);

		Assert.assertTrue(
			_configurationExportImportProcessor.prepareForImport(
				pid, dictionary));

		_assertEquals(
			dictionary,
			HashMapBuilder.<String, Object>put(
				"companyId", _company.getCompanyId()
			).put(
				"groupId", _group.getGroupId()
			).build());

		try {
			_configurationExportImportProcessor.prepareForImport(
				pid,
				HashMapDictionaryBuilder.<String, Object>put(
					"groupExternalReferenceCode", RandomTestUtil.randomString()
				).build());

			Assert.fail();
		}
		catch (PortalException portalException) {
			Assert.assertEquals(
				StringBundler.concat(
					"Unable to import configuration ", pid,
					" because property \"companyWebId\" is required with ",
					"property \"groupExternalReferenceCode\""),
				portalException.getMessage());
		}

		dictionary = HashMapDictionaryBuilder.<String, Object>put(
			"companyWebId", _company.getWebId()
		).put(
			"groupKey", RandomTestUtil.randomString()
		).build();

		try {
			_configurationExportImportProcessor.prepareForImport(
				pid, dictionary);

			Assert.fail();
		}
		catch (PortalException portalException) {
			Assert.assertEquals(
				StringBundler.concat(
					"Unable to import configuration ", pid,
					" because property \"groupKey\" is no longer supported. ",
					"Use \"companyWebId\" and \"groupExternalReferenceCode\" ",
					"instead."),
				portalException.getMessage());
		}

		Assert.assertNull(dictionary.get("companyId"));
	}

	private void _assertEquals(
		Dictionary<String, Object> dictionary,
		Map<String, Object> expectedMap) {

		for (Map.Entry<String, Object> entry : expectedMap.entrySet()) {
			Assert.assertEquals(
				entry.getValue(), dictionary.get(entry.getKey()));
		}

		Assert.assertEquals(expectedMap.size(), dictionary.size());
	}

	private Company _company;

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private ConfigurationExportImportProcessor
		_configurationExportImportProcessor;

	private Group _group;

	@Inject
	private GroupLocalService _groupLocalService;

}