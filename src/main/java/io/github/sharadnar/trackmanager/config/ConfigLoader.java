package io.github.sharadnar.trackmanager.config;

import io.github.sharadnar.trackmanager.model.Position;
import io.github.sharadnar.trackmanager.model.Track;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads {@link AppConfig} from XML using the JDK's built-in DOM parser.
 *
 * <pre>{@code
 * <trackManager updateIntervalMs="500" staleAfterSeconds="10">
 *   <track id="T-001" lat="34.73" lon="-86.59" alt="3000" heading="90" speed="120"/>
 * </trackManager>
 * }</pre>
 */
public final class ConfigLoader {

    private ConfigLoader() {
        // static helpers only
    }

    public static AppConfig load(InputStream xml, Instant startTime) throws ConfigException {
        Document doc = parse(xml);
        Element root = doc.getDocumentElement();
        if (!"trackManager".equals(root.getTagName())) {
            throw new ConfigException("root element must be <trackManager>, found <" + root.getTagName() + ">");
        }

        Duration interval = Duration.ofMillis(longAttr(root, "updateIntervalMs"));
        Duration staleAfter = Duration.ofSeconds(longAttr(root, "staleAfterSeconds"));

        List<Track> seeds = new ArrayList<>();
        NodeList nodes = root.getElementsByTagName("track");
        for (int i = 0; i < nodes.getLength(); i++) {
            Element e = (Element) nodes.item(i);
            try {
                seeds.add(new Track(
                        e.getAttribute("id"),
                        new Position(doubleAttr(e, "lat"), doubleAttr(e, "lon"), doubleAttr(e, "alt")),
                        doubleAttr(e, "heading"),
                        doubleAttr(e, "speed"),
                        startTime));
            } catch (IllegalArgumentException ex) {
                throw new ConfigException("bad <track> #" + (i + 1) + ": " + ex.getMessage(), ex);
            }
        }
        return new AppConfig(interval, staleAfter, seeds);
    }

    private static Document parse(InputStream xml) throws ConfigException {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            // Security: refuse DOCTYPEs so the file cannot pull in external entities (XXE).
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setExpandEntityReferences(false);
            DocumentBuilder builder = factory.newDocumentBuilder();
            builder.setErrorHandler(null); // report errors only through exceptions, not stderr
            return builder.parse(xml);
        } catch (ParserConfigurationException | SAXException | IOException e) {
            throw new ConfigException("could not parse config XML: " + e.getMessage(), e);
        }
    }

    private static long longAttr(Element e, String name) throws ConfigException {
        String raw = requiredAttr(e, name);
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException ex) {
            throw new ConfigException("attribute " + name + " is not a whole number: " + raw, ex);
        }
    }

    private static double doubleAttr(Element e, String name) throws ConfigException {
        String raw = requiredAttr(e, name);
        try {
            return Double.parseDouble(raw); // always uses '.', whatever the machine's locale
        } catch (NumberFormatException ex) {
            throw new ConfigException("attribute " + name + " is not a number: " + raw, ex);
        }
    }

    private static String requiredAttr(Element e, String name) throws ConfigException {
        if (!e.hasAttribute(name)) {
            throw new ConfigException("<" + e.getTagName() + "> is missing attribute " + name);
        }
        return e.getAttribute(name).trim();
    }
}
