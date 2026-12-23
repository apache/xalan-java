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

import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnAbsTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnAdjustDateTimeToTimezoneTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnAdjustDateToTimezoneTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnAdjustTimeToTimezoneTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnAnalyzeStringTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnApplyTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnAvgTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnBaseUriTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnBooleanTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnCeilingTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnCodepointEqualTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnCodepointsToStringTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnCompareTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnConcatTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnContainsTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnContainsTokenTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnCountTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnCurrentDateTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnCurrentDateTimeTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnCurrentTimeTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnDataTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnDateTimeTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnDayFromDateTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnDayFromDateTimeTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnDaysFromDurationTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnDefaultCollationTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnDefaultLanguageTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnDistinctValuesTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnEmptyTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnEndsWithTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnErrorTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnExactlyOneTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnExistsTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnFalseTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnFloorTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnFormatIntegerTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnFunction1Tests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnFunction4Tests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnFunctionArityTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnFunctionLookupTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnFunctionNameTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnGenerateIdTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnHeadTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnHoursFromDatetimeTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnHoursFromDurationTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnHoursFromTimeTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnImplicitTimezoneTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnIndexofTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnInsertbeforeTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnLastTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnLocalNameFromQnameTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnLocalNameTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnLowerCaseTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnMatchesReTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnMatchesTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnMaxTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnMinTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnMinutesFromDatetimeTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnMinutesFromDurationTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnMinutesFromTimeTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnMonthFromDateTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnMonthFromDatetimeTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnMonthsFromDurationTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnNameTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnNamespaceUriForPrefixTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnNamespaceUriFromQnameTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnNamespaceUriTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnNodeNameTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnNormalizeSpaceTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnNormalizeUnicodeTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnNotTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnNumberTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnRandomNumberGeneratorTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnReplaceTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnRootTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnStaticBaseUriTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnStringJoinTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnSubsequenceTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnSumTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnTailTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnTokenizeTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnTrueTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnUpperCaseTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3FnXmlInscopePrefixesTests;
import org.apache.xalan.tests.w3c.xpath3.fn.XPath3StringFunctionTests;
import org.junit.runner.RunWith;
import org.junit.runners.Suite;
import org.junit.runners.Suite.SuiteClasses;

/**
 * Xalan-J XSL 3 test driver entry point, to run W3C XPath 3.1 
 * test cases related to built-in functions from namespace
 * http://www.w3.org/2005/xpath-functions.
 *
 * @author Mukul Gandhi <mukulg@apache.org>
 * 
 * @xsl.usage advanced
 */
@RunWith(Suite.class)
@SuiteClasses({ XPath3FnAbsTests.class, XPath3FnAvgTests.class, XPath3FnAdjustDateToTimezoneTests.class, XPath3FnAdjustDateTimeToTimezoneTests.class, 
	            XPath3FnAdjustTimeToTimezoneTests.class, XPath3FnAnalyzeStringTests.class, XPath3FnApplyTests.class,
	            XPath3FnBaseUriTests.class, XPath3FnBooleanTests.class, XPath3FnCeilingTests.class, XPath3FnCodepointEqualTests.class,
	            XPath3FnCodepointsToStringTests.class, XPath3FnCompareTests.class, XPath3FnConcatTests.class, XPath3FnContainsTests.class,
	            XPath3FnContainsTokenTests.class, XPath3FnCountTests.class, XPath3FnCurrentDateTests.class, XPath3FnCurrentDateTimeTests.class,
	            XPath3FnCurrentTimeTests.class, XPath3FnDataTests.class, XPath3FnDateTimeTests.class, XPath3FnDayFromDateTests.class,
	            XPath3FnDayFromDateTimeTests.class, XPath3FnDaysFromDurationTests.class, XPath3FnDefaultCollationTests.class, 
	            XPath3FnDistinctValuesTests.class, XPath3FnEmptyTests.class, XPath3FnEndsWithTests.class, XPath3FnErrorTests.class,
	            XPath3FnExactlyOneTests.class, XPath3FnExistsTests.class, XPath3FnFalseTests.class, XPath3FnFloorTests.class,
	            XPath3FnFormatIntegerTests.class, XPath3FnFunctionLookupTests.class, XPath3FnFunctionArityTests.class,
	            XPath3FnFunctionNameTests.class, XPath3FnGenerateIdTests.class, XPath3FnHeadTests.class, XPath3FnHoursFromDatetimeTests.class,
	            XPath3FnHoursFromDurationTests.class, XPath3FnHoursFromTimeTests.class, XPath3FnImplicitTimezoneTests.class, XPath3FnIndexofTests.class,
	            XPath3FnInsertbeforeTests.class, XPath3FnXmlInscopePrefixesTests.class, XPath3FnLastTests.class, XPath3FnLocalNameTests.class,
	            XPath3FnLocalNameFromQnameTests.class, XPath3FnLowerCaseTests.class, XPath3FnMaxTests.class, XPath3FnMatchesTests.class,
	            XPath3FnMatchesReTests.class, XPath3FnMinTests.class, XPath3FnMinutesFromDatetimeTests.class, XPath3FnMinutesFromDurationTests.class,
	            XPath3FnMinutesFromTimeTests.class, XPath3FnMonthFromDateTests.class, XPath3FnMonthsFromDurationTests.class,XPath3FnMonthFromDatetimeTests.class,
	            XPath3FnNameTests.class, XPath3FnNamespaceUriTests.class, XPath3FnNamespaceUriForPrefixTests.class, XPath3FnNamespaceUriFromQnameTests.class,
	            XPath3FnNodeNameTests.class, XPath3FnNormalizeSpaceTests.class, XPath3FnNormalizeUnicodeTests.class, XPath3FnNotTests.class,
	            XPath3FnNumberTests.class, XPath3FnRandomNumberGeneratorTests.class, XPath3FnTailTests.class, XPath3FnTrueTests.class,
	            XPath3FnFunction4Tests.class, XPath3FnReplaceTests.class, XPath3FnUpperCaseTests.class, XPath3FnStringJoinTests.class,
	            XPath3FnFunction1Tests.class, XPath3StringFunctionTests.class, XPath3FnStaticBaseUriTests.class, XPath3FnSumTests.class, 
	            XPath3FnTokenizeTests.class, XPath3FnSubsequenceTests.class, XPath3FnDefaultLanguageTests.class, XPath3FnRootTests.class })
public class W3CXPath3FnBuiltInFuncTests {
	
}
