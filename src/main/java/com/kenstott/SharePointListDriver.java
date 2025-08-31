/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to you under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.kenstott;

import org.apache.calcite.jdbc.Driver;

import java.sql.Connection;
import java.sql.DriverPropertyInfo;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.util.Properties;
import java.util.logging.Logger;

/**
 * JDBC driver for SharePoint Lists using Apache Calcite.
 * 
 * <p>This driver provides SQL access to SharePoint Lists for data integration,
 * analytics, and reporting purposes.</p>
 * 
 * <p>Connection string format:</p>
 * <pre>
 * jdbc:sharepoint:paramName=paramValue;paramName2=paramValue2
 * </pre>
 * 
 * <p>Example connection strings:</p>
 * <ul>
 * <li>Site URL: jdbc:sharepoint:siteUrl='https://company.sharepoint.com/sites/test'</li>
 * <li>With auth: jdbc:sharepoint:siteUrl='https://company.sharepoint.com/sites/test';authType=CLIENT_CREDENTIALS;clientId=xxx;clientSecret=xxx;tenantId=xxx</li>
 * </ul>
 * 
 * <p>Available parameters:</p>
 * <ul>
 * <li>siteUrl - SharePoint site URL</li>
 * <li>authType - Authentication type (CLIENT_CREDENTIALS, DEVICE_CODE, etc.)</li>
 * <li>clientId - Azure client/application ID</li>
 * <li>clientSecret - Azure client secret</li>
 * <li>tenantId - Azure tenant ID</li>
 * </ul>
 */
public class SharePointListDriver implements java.sql.Driver {
    private final Driver delegate;
    
    static {
        try {
            java.sql.DriverManager.registerDriver(new SharePointListDriver());
        } catch (SQLException e) {
            throw new RuntimeException("Failed to register SharePointListDriver", e);
        }
    }
    
    public SharePointListDriver() {
        this.delegate = new Driver();
    }
    
    @Override
    public Connection connect(String url, Properties info) throws SQLException {
        if (!acceptsURL(url)) {
            return null;
        }
        
        String transformedUrl = transformUrl(url, info);
        return delegate.connect(transformedUrl, info);
    }
    
    @Override
    public boolean acceptsURL(String url) throws SQLException {
        return url != null && url.startsWith("jdbc:sharepoint:");
    }
    
    @Override
    public DriverPropertyInfo[] getPropertyInfo(String url, Properties info) throws SQLException {
        String transformedUrl = transformUrl(url, info);
        return delegate.getPropertyInfo(transformedUrl, info);
    }
    
    @Override
    public int getMajorVersion() {
        return delegate.getMajorVersion();
    }
    
    @Override
    public int getMinorVersion() {
        return delegate.getMinorVersion();
    }
    
    @Override
    public boolean jdbcCompliant() {
        return delegate.jdbcCompliant();
    }
    
    @Override
    public Logger getParentLogger() throws SQLFeatureNotSupportedException {
        return delegate.getParentLogger();
    }
    
    private String transformUrl(String sharepointUrl, Properties info) {
        // Extract parameters from the SharePoint URL
        String params = sharepointUrl.substring("jdbc:sharepoint:".length());
        
        // Build the Calcite connection URL with SharePoint List schema factory
        StringBuilder calciteUrl = new StringBuilder("jdbc:calcite:");
        
        // Build the model JSON inline - need to use 'inline:' prefix for inline JSON
        StringBuilder model = new StringBuilder();
        model.append("inline:{");
        model.append("\"version\":\"1.0\",");
        model.append("\"defaultSchema\":\"sharepoint\",");
        model.append("\"schemas\":[{");
        model.append("\"name\":\"sharepoint\",");
        model.append("\"type\":\"custom\",");
        model.append("\"factory\":\"org.apache.calcite.adapter.sharepoint.SharePointListSchemaFactory\",");
        model.append("\"operand\":{");
        
        // Parse the parameters and add them to the operand
        boolean first = true;
        if (!params.isEmpty()) {
            String[] paramPairs = params.split(";");
            for (String paramPair : paramPairs) {
                if (paramPair.contains("=")) {
                    String[] keyValue = paramPair.split("=", 2);
                    if (keyValue.length == 2) {
                        String key = keyValue[0].trim();
                        String value = keyValue[1].trim();
                        
                        // Remove quotes if present
                        if (value.startsWith("'") && value.endsWith("'")) {
                            value = value.substring(1, value.length() - 1);
                        }
                        
                        if (!first) {
                            model.append(",");
                        }
                        model.append("\"").append(key).append("\":\"").append(escapeJson(value)).append("\"");
                        first = false;
                    }
                }
            }
        }
        
        model.append("}}]}");
        
        calciteUrl.append("model=").append(model);
        
        // Add additional Calcite properties for PostgreSQL compatibility
        calciteUrl.append(";lex=ORACLE");
        calciteUrl.append(";unquotedCasing=TO_LOWER");
        calciteUrl.append(";quoting=DOUBLE_QUOTE");
        calciteUrl.append(";caseSensitive=false");
        
        return calciteUrl.toString();
    }
    
    private String escapeJson(String value) {
        return value.replace("\\", "\\\\")
                   .replace("\"", "\\\"")
                   .replace("\n", "\\n")
                   .replace("\r", "\\r")
                   .replace("\t", "\\t");
    }
}