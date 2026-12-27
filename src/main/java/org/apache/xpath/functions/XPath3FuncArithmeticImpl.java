package org.apache.xpath.functions;

import java.math.BigDecimal;
import java.math.BigInteger;

import org.apache.xalan.xslt.util.XslTransformEvaluationHelper;
import org.apache.xpath.XPathCollationSupport;
import org.apache.xpath.XPathContext;
import org.apache.xpath.objects.ResultSequence;
import org.apache.xpath.objects.XObject;

import xml.xpath31.processor.types.XSBoolean;
import xml.xpath31.processor.types.XSDate;
import xml.xpath31.processor.types.XSDateTime;
import xml.xpath31.processor.types.XSDayTimeDuration;
import xml.xpath31.processor.types.XSDecimal;
import xml.xpath31.processor.types.XSDouble;
import xml.xpath31.processor.types.XSFloat;
import xml.xpath31.processor.types.XSInteger;
import xml.xpath31.processor.types.XSString;
import xml.xpath31.processor.types.XSYearMonthDuration;

/**
 * Class definition, having utility methods for XPath 3.1
 * function fn:max, fn:min evaluations.
 * 
 * @author Mukul Gandhi <mukulg@apache.org>
 * 
 * @xsl.usage advanced
 */
public class XPath3FuncArithmeticImpl extends FunctionMultiArgs {

	private static final long serialVersionUID = -8630845392563981338L;
	
	/**
	 * Class field, to denote whether an XPath 3.1 function
	 * fn:max, or fn:min has been evaluated.
	 */
	protected boolean m_is_max_calc = false;
	
	/**
	 * Method definition, to get maximum, minimum value from a supplied
	 * sequence of xdm xs:float values.
	 * 
	 * @param rSeq                        The supplied xdm sequence, of 
	 *                                    xs:float values.
	 * @return                            An xdm xs:float value
	 * @throws javax.xml.transform.TransformerException
	 */
	protected XSFloat getMaxAndMinValueFromXSFloatSequence(ResultSequence rSeq) 
			                                                                  throws javax.xml.transform.TransformerException {
		
		XSFloat result = null;
		
		XSFloat xsFloat = (XSFloat)(rSeq.item(0));
		
		if (xsFloat.nan()) {
		   result = xsFloat;
		   
		   return result;
		}

		float minValueTemp = xsFloat.floatValue();

		int size1 = rSeq.size();

		for (int idx = 1; idx < size1; idx++) {
			XSFloat xsFloat2 = (XSFloat)(rSeq.item(idx));
			
			if (xsFloat2.nan()) {
				result = xsFloat2;

				return result;
			}
			
			float flt = xsFloat2.floatValue();
			
			boolean cmpResult = (m_is_max_calc ? (flt > minValueTemp) : (flt < minValueTemp)); 
			
			if (cmpResult) {
				minValueTemp = flt;   
			}
		}

		result = new XSFloat(minValueTemp);

		return result;
	}

	/**
	 * Method definition, to get maximum, minimum value from a supplied
	 * sequence of xdm xs:double values.
	 * 
	 * @param rSeq                        The supplied xdm sequence, of 
	 *                                    xs:double values.
	 * @return                            An xdm xs:double value
	 * @throws javax.xml.transform.TransformerException
	 */
	protected XSDouble getMaxAndMinValueFromXSDoubleSequence(ResultSequence rSeq) 
			                                                                    throws javax.xml.transform.TransformerException {
		
		XSDouble result = null;
		
		XSDouble xsDouble = (XSDouble)(rSeq.item(0));
		
		if (xsDouble.nan()) {
		   result = xsDouble;
		   
		   return result;
		}

		double minValueTemp = xsDouble.doubleValue();

		int size1 = rSeq.size();

		for (int idx = 1; idx < size1; idx++) {
			xsDouble = (XSDouble)(rSeq.item(idx));
			
			if (xsDouble.nan()) {
				result = xsDouble;

				return result;
			}
			
			double dbl = ((XSDouble)(rSeq.item(idx))).doubleValue();
			
			boolean cmpResult = (m_is_max_calc ? (dbl > minValueTemp) : (dbl < minValueTemp));
			
			if (cmpResult) {
				minValueTemp = dbl;   
			}
		}

		result = new XSDouble(minValueTemp);

		return result;
	}
	
	/**
	 * Method definition, to get maximum, minimum value from a supplied
	 * sequence of xdm xs:integer values.
	 * 
	 * @param rSeq                        The supplied xdm sequence, of 
	 *                                    xs:integer values.
	 * @return                            An xdm xs:integer value
	 * @throws javax.xml.transform.TransformerException
	 */
	protected XSInteger getMaxAndMinValueFromXSIntegerSequence(ResultSequence rSeq) 
			                                                                      throws javax.xml.transform.TransformerException {
		
		XSInteger result = null;

		BigInteger bigIntTemp = ((XSInteger)(rSeq.item(0))).intValue();

		int size1 = rSeq.size();

		for (int idx = 1; idx < size1; idx++) {
			BigInteger bigInt1 = ((XSInteger)(rSeq.item(idx))).intValue();
			
			boolean cmpResult = (m_is_max_calc ? (bigInt1.compareTo(bigIntTemp) > 0) : (bigInt1.compareTo(bigIntTemp) < 0));
			
			if (cmpResult) {
				bigIntTemp = bigInt1;   
			}
		}

		result = new XSInteger(bigIntTemp);

		return result;
	}
	
	/**
	 * Method definition, to get maximum, minimum value from a supplied
	 * sequence of xdm xs:decimal values.
	 * 
	 * @param rSeq                        The supplied xdm sequence, of 
	 *                                    xs:decimal values.
	 * @return                            An xdm xs:decimal value
	 * @throws javax.xml.transform.TransformerException
	 */
	protected XSDecimal getMaxAndMinValueFromXSDecimalSequence(ResultSequence rSeq) 
			                                                                      throws javax.xml.transform.TransformerException {
		
		XSDecimal result = null;

		BigDecimal bigDecimalTemp = ((XSDecimal)(rSeq.item(0))).getValue();

		int size1 = rSeq.size();

		for (int idx = 1; idx < size1; idx++) {
			BigDecimal bigDecimal1 = ((XSDecimal)(rSeq.item(idx))).getValue();
			
			boolean cmpResult = (m_is_max_calc ? (bigDecimal1.compareTo(bigDecimalTemp) > 0) : (bigDecimal1.compareTo(bigDecimalTemp) < 0));
			
			if (cmpResult) {
			   bigDecimalTemp = bigDecimal1;   
			}
		}

		result = new XSDecimal(bigDecimalTemp);

		return result;
	}


	/**
	 * Method definition, to get maximum, minimum value from a supplied
	 * sequence of xdm xs:string values.
	 * 
	 * @param rSeq                       The supplied xdm sequence, of 
	 *                                   xs:string values.
	 * @param collationUri               The supplied collation uri
	 * @param xctxt                      An XPath context object
	 * @return                           An xdm xs:string value
	 * @throws javax.xml.transform.TransformerException
	 */
	protected XSString getMaxAndMinValueFromXSStringSequence(ResultSequence rSeq, String collationUri, 
																                                     XPathContext xctxt) throws javax.xml.transform.TransformerException {
		XSString result = (XSString)(rSeq.item(0));

		XPathCollationSupport xpathCollationSupport = xctxt.getXPathCollationSupport();

		int size1 = rSeq.size();

		for (int idx = 1; idx < size1; idx++) {
			XSString xsString = (XSString)(rSeq.item(idx));
			
			boolean cmpResult = (m_is_max_calc ? (xpathCollationSupport.compareStringsUsingCollation(xsString.stringValue(), 
					                                                             result.stringValue(), collationUri) > 0) : 
					                                                             (xpathCollationSupport.compareStringsUsingCollation(xsString.stringValue(), 
					                                                                      result.stringValue(), collationUri) < 0));
			
			if (cmpResult) {
				result = xsString;  
			}
		}

		return result;
	}
	
	/**
	 * Method definition, to get maximum, minimum value from a supplied
	 * sequence of xdm xs:boolean values.
	 * 
	 * @param rSeq                    The supplied xdm sequence, of 
	 *                                xs:boolean values.
	 * @return                        An xdm xs:boolean value
	 * @throws javax.xml.transform.TransformerException 
	 */
	protected XSBoolean getMaxAndMinValueFromXSBooleanSequence(ResultSequence rSeq) 
			                                                                      throws javax.xml.transform.TransformerException {
		
		XSBoolean result = new XSBoolean(true);

		int size1 = rSeq.size();
		
		for (int idx = 0; idx < size1; idx++) {
		   XSBoolean xsBoolean = (XSBoolean)(rSeq.item(idx));
		   
		   boolean cmpResult = (m_is_max_calc ? xsBoolean.bool() : !xsBoolean.bool());
		   
		   if (cmpResult) {
			  result = xsBoolean;
			  
			  break;
		   }
		}

		return result;
	}

	/**
	 * Method definition, to get maximum, minimum value from a supplied
	 * sequence of xdm xs:date values.
	 * 
	 * @param rSeq                    The supplied xdm sequence, of 
	 *                                xs:date values.
	 * @return                        An xdm xs:date value
	 * @throws javax.xml.transform.TransformerException 
	 */
	protected XSDate getMaxAndMinValueFromXSDateSequence(ResultSequence rSeq) 
			                                                                throws javax.xml.transform.TransformerException {
		
		XSDate result = (XSDate)(rSeq.item(0));

		int size1 = rSeq.size();

		for (int idx = 1; idx < size1; idx++) {
			XSDate xsDate = (XSDate)(rSeq.item(idx));
			
			boolean cmpResult = (m_is_max_calc ? xsDate.gt(result) : xsDate.lt(result));
			
			if (cmpResult) {
				result = xsDate;   
			}
		}

		return result;
	}

	/**
	 * Method definition, to get maximum, minimum value from a supplied
	 * sequence of xdm xs:yearMonthDuration values.
	 * 
	 * @param rSeq                    The supplied xdm sequence, of 
	 *                                xs:yearMonthDuration values.
	 * @return                        An xdm xs:yearMonthDuration value
	 * @throws javax.xml.transform.TransformerException 
	 */
	protected XSYearMonthDuration getMaxAndMinValueFromXSYearMonthDurationSequence(ResultSequence rSeq) 
			                                                                                          throws javax.xml.transform.TransformerException {
		
		XSYearMonthDuration result = (XSYearMonthDuration)(rSeq.item(0));

		int size1 = rSeq.size();

		for (int idx = 1; idx < size1; idx++) {
			XSYearMonthDuration xsYearMonthDuration = (XSYearMonthDuration)(rSeq.item(idx));
			
			boolean cmpResult = (m_is_max_calc ? xsYearMonthDuration.gt(result) : xsYearMonthDuration.lt(result));
			
			if (cmpResult) {
				result = xsYearMonthDuration;   
			}
		}

		return result;
	}

	/**
	 * Method definition, to get maximum, minimum value from a supplied
	 * sequence of xdm xs:dayTimeDuration values.
	 * 
	 * @param rSeq                    The supplied xdm sequence, of 
	 *                                xs:dayTimeDuration values.
	 * @return                        An xdm xs:dayTimeDuration value
	 * @throws javax.xml.transform.TransformerException 
	 */
	protected XSDayTimeDuration getMaxAndMinValueFromXSDayTimeDurationSequence(ResultSequence rSeq) 
			                                                                                      throws javax.xml.transform.TransformerException {
		
		XSDayTimeDuration result = (XSDayTimeDuration)(rSeq.item(0));

		int size1 = rSeq.size();

		for (int idx = 1; idx < size1; idx++) {
			XSDayTimeDuration xsDayTimeDuration = (XSDayTimeDuration)(rSeq.item(idx));
			
			boolean cmpResult = (m_is_max_calc ? xsDayTimeDuration.gt(result) : xsDayTimeDuration.lt(result));
			
			if (cmpResult) {
				result = xsDayTimeDuration;   
			}
		}

		return result;
	}

	/**
	 * Method definition, to get maximum, minimum value from a supplied
	 * sequence of xdm xs:dateTime values.
	 * 
	 * @param rSeq                    The supplied xdm sequence, of 
	 *                                xs:dateTime values. 
	 * @return                        An xdm xs:dateTime value
	 * @throws javax.xml.transform.TransformerException 
	 */
	protected XSDateTime getMaxAndMinValueFromXSDateTimeSequence(ResultSequence rSeq) 
			                                                                        throws javax.xml.transform.TransformerException {
		
		XSDateTime result = (XSDateTime)(rSeq.item(0));

		int size1 = rSeq.size();

		for (int idx = 1; idx < size1; idx++) {
			XSDateTime xsDateTime = (XSDateTime)(rSeq.item(idx));
			
			boolean cmpResult = (m_is_max_calc ? xsDateTime.gt(result) : xsDateTime.lt(result));
			
			if (cmpResult) {
				result = xsDateTime;   
			}
		}

		return result;
	}

	/**
	 * Method definition, to get collation uri, for function 
	 * call fn:max, fn:min evaluation. 
	 * 
	 * @param xctxt                       An XPath context object
	 * @return                            The value of collation uri
	 * @throws javax.xml.transform.TransformerException
	 */
	protected String getCollationUri(XPathContext xctxt) throws javax.xml.transform.TransformerException {

		String collationUri = xctxt.getDefaultCollation();

		if (m_arg1 != null) {
			XObject XObjArg1 = getFunctionArgEffectiveValue(m_arg1, xctxt);

			if ((XObjArg1 instanceof ResultSequence) && (((ResultSequence)XObjArg1).size() == 0)) {
				collationUri = xctxt.getDefaultCollation();   
			}
			else {
				// A collation uri has been, explicitly provided during function call fn:max, fn:min
				
				collationUri = XslTransformEvaluationHelper.getStrVal(XObjArg1); 
			}
		}

		return collationUri;
	}

}
