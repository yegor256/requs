/*
 * SPDX-FileCopyrightText: Copyright (c) 2009-2026 Yegor Bugayenko
 * SPDX-License-Identifier: MIT
 */
package org.requs;

import java.io.StringReader;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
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
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

/**
 * Tests type links in the generated report.
 *
 * @since 0.1
 */
final class ReportLinksTest {

    @Test
    void resolvesBindingsInMainSteps() throws Exception {
        MatcherAssert.assertThat(
            "The main step should link its exact bindings",
            ReportLinksTest.links("not(ancestor::*[@class='exception'])"),
            Matchers.containsInAnyOrder("vault=#Vault", "file=#File", "key=#Key")
        );
    }

    @Test
    void resolvesBindingsInAlternateSteps() throws Exception {
        MatcherAssert.assertThat(
            "The alternate step should link its exact bindings",
            ReportLinksTest.links("ancestor::*[@class='exception']"),
            Matchers.containsInAnyOrder("vault=#Vault", "file=#File", "key=#Key")
        );
    }

    private static List<String> links(final String flow) throws Exception {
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
        final DocumentBuilderFactory parser = DocumentBuilderFactory.newInstance();
        parser.setNamespaceAware(true);
        final Document html;
        try (
            StringReader source = new StringReader(spec);
            StringWriter report = new StringWriter()
        ) {
            TransformerFactory.newInstance().newTransformer(
                new StreamSource(
                    Objects.requireNonNull(
                        ReportLinksTest.class.getResource("/org/requs/requs.xsl")
                    ).toExternalForm()
                )
            ).transform(new StreamSource(source), new StreamResult(report));
            try (StringReader rendered = new StringReader(report.toString())) {
                html = parser.newDocumentBuilder().parse(new InputSource(rendered));
            }
        }
        final XPath xpath = XPathFactory.newInstance().newXPath();
        final NodeList nodes = (NodeList) xpath.evaluate(
            String.format(
                "//*[local-name()='div' and @class='step'][%s]/*[local-name()='a']", flow
            ),
            html, XPathConstants.NODESET
        );
        final List<String> pairs = new ArrayList<>(3);
        for (int idx = 0; idx < nodes.getLength(); ++idx) {
            final Node node = nodes.item(idx);
            pairs.add(
                String.format(
                    "%s=%s", node.getTextContent(),
                    node.getAttributes().getNamedItem("href").getNodeValue()
                )
            );
        }
        return pairs;
    }
}
