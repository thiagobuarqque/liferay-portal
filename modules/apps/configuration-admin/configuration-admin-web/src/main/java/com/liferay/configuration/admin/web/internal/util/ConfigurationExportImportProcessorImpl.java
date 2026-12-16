/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.configuration.admin.web.internal.util;

import com.liferay.configuration.admin.exportimport.ConfigurationExportImportProcessor;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.configuration.metatype.annotations.ExtendedObjectClassDefinition;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.util.GetterUtil;

import java.io.Serializable;

import java.util.Dictionary;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Drew Brokke
 */
@Component(service = ConfigurationExportImportProcessor.class)
public class ConfigurationExportImportProcessorImpl
	implements ConfigurationExportImportProcessor {

	@Override
	public boolean prepareForExport(
			String pid, Dictionary<String, Object> properties)
		throws PortalException {

		boolean prepared = false;

		for (ExtendedObjectClassDefinition.Scope scope :
				ExtendedObjectClassDefinition.Scope.values()) {

			String propertyKey = scope.getPropertyKey();

			if (propertyKey == null) {
				continue;
			}

			Object internalIdentifier = properties.remove(propertyKey);

			if (internalIdentifier == null) {
				continue;
			}

			Serializable portableIdentifier = null;

			if (scope.equals(ExtendedObjectClassDefinition.Scope.COMPANY)) {
				portableIdentifier = _getWebId(
					GetterUtil.getLong(internalIdentifier));
			}
			else if (scope.equals(ExtendedObjectClassDefinition.Scope.GROUP)) {
				Group group = _groupLocalService.getGroup(
					GetterUtil.getLong(internalIdentifier));

				properties.put(
					ExtendedObjectClassDefinition.Scope.COMPANY.
						getPortablePropertyKey(),
					_getWebId(group.getCompanyId()));

				portableIdentifier = group.getExternalReferenceCode();
			}
			else {
				continue;
			}

			if (_log.isInfoEnabled()) {
				_log.info(
					String.format(
						"For pid %s: replacing internal identifier %s with " +
							"portable identifier %s",
						pid, internalIdentifier, portableIdentifier));
			}

			properties.put(scope.getPortablePropertyKey(), portableIdentifier);

			prepared = true;
		}

		return prepared;
	}

	@Override
	public boolean prepareForImport(
			String pid, Dictionary<String, Object> properties)
		throws PortalException {

		if (properties.get("groupKey") != null) {
			throw new PortalException(
				StringBundler.concat(
					"Unable to import configuration ", pid,
					" because property \"groupKey\" is no longer supported. ",
					"Use \"companyWebId\" and \"groupExternalReferenceCode\" ",
					"instead."));
		}

		boolean prepared = false;

		long companyId = 0;

		for (ExtendedObjectClassDefinition.Scope scope :
				ExtendedObjectClassDefinition.Scope.values()) {

			String portablePropertyKey = scope.getPortablePropertyKey();

			if (portablePropertyKey == null) {
				continue;
			}

			Object portableIdentifier = properties.remove(portablePropertyKey);

			if (portableIdentifier == null) {
				continue;
			}

			Serializable internalIdentifier = null;

			if (scope.equals(ExtendedObjectClassDefinition.Scope.COMPANY)) {
				Company company = _companyLocalService.getCompanyByWebId(
					(String)portableIdentifier);

				companyId = company.getCompanyId();

				internalIdentifier = companyId;
			}
			else if (scope.equals(ExtendedObjectClassDefinition.Scope.GROUP)) {
				if (companyId == 0) {
					throw new PortalException(
						StringBundler.concat(
							"Unable to import configuration ", pid,
							" because property \"",
							ExtendedObjectClassDefinition.Scope.COMPANY.
								getPortablePropertyKey(),
							"\" is required with property \"",
							portablePropertyKey, "\""));
				}

				Group group =
					_groupLocalService.getGroupByExternalReferenceCode(
						(String)portableIdentifier, companyId);

				internalIdentifier = group.getGroupId();
			}
			else {
				continue;
			}

			if (_log.isInfoEnabled()) {
				_log.info(
					String.format(
						"For pid %s: replacing portable identifier %s with " +
							"internal identifier %s",
						pid, portableIdentifier, internalIdentifier));
			}

			properties.put(scope.getPropertyKey(), internalIdentifier);

			prepared = true;
		}

		return prepared;
	}

	private String _getWebId(long companyId) throws PortalException {
		Company company = _companyLocalService.getCompany(companyId);

		return company.getWebId();
	}

	private static final Log _log = LogFactoryUtil.getLog(
		ConfigurationExportImportProcessorImpl.class);

	@Reference
	private CompanyLocalService _companyLocalService;

	@Reference
	private GroupLocalService _groupLocalService;

}