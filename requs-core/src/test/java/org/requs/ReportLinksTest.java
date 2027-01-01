/*
 * SPDX-FileCopyrightText: Copyright (c) 2009-2026 Yegor Bugayenko
 * SPDX-License-Identifier: MIT
 */
package org.requs;

import java.io.StringReader;
import java.io.StringWriter;
import java.nio.file.Paths;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;
import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathFactory;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.xml.sax.InputSource;

/**
 * Tests type links in the generated report.
 *
 * @since 0.1
 */
final class ReportLinksTest {

    @Test
    void resolvesBindingsInAlternateSteps() throws Exception {
        final String spec = String.join(
            "",
            "<spec><types>",
            "<type><name>Vault</name></type>",
            "<type><name>File</name></type>",
            "<type><name>Key</name></type>",
            "</types><methods><method><id>UC1</id>",
            "<object>vault</object><signature>archives</signature>",
            "<result>file</result><args><arg>key</arg></args>",
            "<bindings><binding><name>_self</name><type>Vault</type></binding>",
            "<binding><name>vault</name><type>Vault</type></binding>",
            "<binding><name>file</name><type>File</type></binding>",
            "<binding><name>key</name><type>Key</type></binding></bindings>",
            "<steps><step><number>1</number><object>vault</object>",
            "<signature>updates</signature><result>file</result>",
            "<args><arg>key</arg></args><exceptions><exception><when>archiving fails</when>",
            "<steps><step><number>1</number><object>vault</object>",
            "<signature>deletes</signature><result>file</result>",
            "<args><arg>key</arg></args></step></steps>",
            "</exception></exceptions></step></steps></method></methods></spec>"
        );
        final StringWriter report = new StringWriter();
        TransformerFactory.newInstance().newTransformer(
            new StreamSource(Paths.get("src/main/xsl/requs.xsl").toFile())
        ).transform(new StreamSource(new StringReader(spec)), new StreamResult(report));
        final DocumentBuilderFactory parser = DocumentBuilderFactory.newInstance();
        parser.setNamespaceAware(true);
        final Document html = parser.newDocumentBuilder().parse(
            new InputSource(new StringReader(report.toString()))
        );
        final XPath xpath = XPathFactory.newInstance().newXPath();
        final String steps = "//*[local-name()='div' and @class='step']";
        final String links = "/*[local-name()='a'][@href='#Vault' or @href='#File' or @href='#Key']";
        MatcherAssert.assertThat(
            "The main step should link its three bindings",
            xpath.evaluate(
                String.format("count(%s[not(ancestor::*[@class='exception'])]%s)", steps, links),
                html, XPathConstants.NUMBER
            ),
            Matchers.equalTo(3.0)
        );
        MatcherAssert.assertThat(
            "The alternate step should link the same three bindings",
            xpath.evaluate(
                String.format("count(%s[ancestor::*[@class='exception']]%s)", steps, links),
                html, XPathConstants.NUMBER
            ),
            Matchers.equalTo(3.0)
        );
    }
}
