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

import org.apache.xalan.tests.w3c.xpath3.op.XPath3ExceptTests;
import org.apache.xalan.tests.w3c.xpath3.op.XPath3IntersectTests;
import org.apache.xalan.tests.w3c.xpath3.op.XPath3IsSameNodeTests;
import org.apache.xalan.tests.w3c.xpath3.op.XPath3OpTestsFive;
import org.apache.xalan.tests.w3c.xpath3.op.XPath3OpTestsFour;
import org.apache.xalan.tests.w3c.xpath3.op.XPath3OpTestsSix;
import org.apache.xalan.tests.w3c.xpath3.op.XPath3OpTestsThreePart2;
import org.apache.xalan.tests.w3c.xpath3.op.XPath3QnameEqualTests;
import org.apache.xalan.tests.w3c.xpath3.op.XPath3RangeExprTests;
import org.apache.xalan.tests.w3c.xpath3.op.XPath3UnionTests;
import org.junit.runner.RunWith;
import org.junit.runners.Suite;
import org.junit.runners.Suite.SuiteClasses;

/**
 * Xalan-J XSL 3 test driver entry point, to run W3C XPath 3.1 
 * test cases from W3C XPath 3.1 test set files op/...
 *
 * @author Mukul Gandhi <mukulg@apache.org>
 * 
 * @xsl.usage advanced
 */
@RunWith(Suite.class)
@SuiteClasses({ XPath3ExceptTests.class, XPath3OpTestsFour.class, XPath3IntersectTests.class, XPath3IsSameNodeTests.class, 
	            XPath3OpTestsFive.class, XPath3OpTestsFour.class, XPath3QnameEqualTests.class, XPath3RangeExprTests.class, 
	            XPath3UnionTests.class, XPath3OpTestsSix.class, XPath3OpTestsThreePart2.class })
public class W3CXPath3OpTestsTwo {
	
}
