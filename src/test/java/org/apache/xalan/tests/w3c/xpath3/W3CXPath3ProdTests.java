/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements. See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License. You may obtain a copy of the License at
 * 
 *      http://www.apache.org/licenses/LICENSE-2.0
 * 
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.apache.xalan.tests.w3c.xpath3;

import org.apache.xalan.tests.w3c.xpath3.prod.XPath3ArrowPostfixTests;
import org.apache.xalan.tests.w3c.xpath3.prod.XPath3AxisStepAbbrTests;
import org.apache.xalan.tests.w3c.xpath3.prod.XPath3AxisTestCollection;
import org.apache.xalan.tests.w3c.xpath3.prod.XPath3CastExprTests;
import org.apache.xalan.tests.w3c.xpath3.prod.XPath3CastableExprTests;
import org.apache.xalan.tests.w3c.xpath3.prod.XPath3ForClauseTests;
import org.apache.xalan.tests.w3c.xpath3.prod.XPath3GeneralCompTests;
import org.apache.xalan.tests.w3c.xpath3.prod.XPath3GeneralcompEqTests;
import org.apache.xalan.tests.w3c.xpath3.prod.XPath3GeneralcompGeTests;
import org.apache.xalan.tests.w3c.xpath3.prod.XPath3GeneralcompNeTests;
import org.apache.xalan.tests.w3c.xpath3.prod.XPath3IfExprTests;
import org.apache.xalan.tests.w3c.xpath3.prod.XPath3InlineFunctionExprTests;
import org.apache.xalan.tests.w3c.xpath3.prod.XPath3InstanceOfExprTests;
import org.apache.xalan.tests.w3c.xpath3.prod.XPath3LetClauseTests;
import org.apache.xalan.tests.w3c.xpath3.prod.XPath3LiteralTests;
import org.apache.xalan.tests.w3c.xpath3.prod.XPath3OrExprTests;
import org.apache.xalan.tests.w3c.xpath3.prod.XPath3QuantifiedExprTests;
import org.junit.runner.RunWith;
import org.junit.runners.Suite;
import org.junit.runners.Suite.SuiteClasses;

/**
 * Xalan-J XSL 3 test driver entry point, to run W3C XPath 3.1 
 * test cases from W3C XPath 3.1 test set files prod/...
 *
 * @author Mukul Gandhi <mukulg@apache.org>
 * 
 * @xsl.usage advanced
 */
@RunWith(Suite.class)
@SuiteClasses({ XPath3ArrowPostfixTests.class, XPath3AxisStepAbbrTests.class, XPath3AxisTestCollection.class, XPath3CastableExprTests.class,
	            XPath3CastExprTests.class, XPath3ForClauseTests.class, XPath3GeneralcompEqTests.class, XPath3GeneralcompGeTests.class,
	            XPath3GeneralcompNeTests.class, XPath3GeneralCompTests.class, XPath3IfExprTests.class, XPath3InlineFunctionExprTests.class,
	            XPath3InstanceOfExprTests.class, XPath3LetClauseTests.class, XPath3LiteralTests.class, XPath3OrExprTests.class,
	            XPath3QuantifiedExprTests.class })
public class W3CXPath3ProdTests {
	
}
