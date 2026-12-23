/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements. See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership. The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
/*
 * $Id$
 */
package org.apache.xpath.functions;

import javax.xml.transform.SourceLocator;
import javax.xml.transform.TransformerException;

import org.apache.xml.dtm.DTM;
import org.apache.xml.dtm.DTMCursorIterator;
import org.apache.xpath.XPathContext;
import org.apache.xpath.objects.ResultSequence;
import org.apache.xpath.objects.XMLNodeCursorImpl;
import org.apache.xpath.objects.XObject;

/**
 * Implementation of an XPath 3.1 function fn:root.
 * 
 * @author Mukul Gandhi <mukulg@apache.org>
 * 
 * @xsl.usage advanced
 */
public class FuncRoot extends FunctionMultiArgs {
	
	   private static final long serialVersionUID = -7868705139354872185L;
	   
	   /**
	    * Class constructor.
	    */
	   public FuncRoot() {
		   m_arity = new Short[] { 0, 1 };
	   }

	   /**
		 * Evaluate the function. The function must return a valid object.
		 * 
		 * @param xctxt                        An XPath context object
		 * @return                             A valid XObject
		 *
		 * @throws javax.xml.transform.TransformerException
		 */
	   public XObject execute(XPathContext xctxt) throws javax.xml.transform.TransformerException {
	    
		   XObject result = null;
		   
		   SourceLocator srcLocator = xctxt.getSAXLocator();
		   
		   if (m_arg1 != null) {
			  throw new TransformerException("XPDY0002: An XPath 3.1 function 'root' cannot have more than one argument.", srcLocator);  
		   }
		   
		   int nextNode = DTM.NULL;
		   
		   if (m_arg0 != null) {
		       XObject xObj0 = getFunctionArgEffectiveValue(m_arg0, xctxt);
		       
		       if (xObj0 instanceof ResultSequence) {
		    	   ResultSequence rSeq = (ResultSequence)xObj0;
		    	   int size1 = rSeq.size();
		    	   		    	   		    	   
		    	   if (size1 == 1) {
		    		   xObj0 = rSeq.item(0); 
		    	   }
		    	   else if (size1 == 0) {
		    		   result = new ResultSequence();

		    		   return result;
		    	   }
		    	   else {
		    		   throw new TransformerException("XPDY0002: An XPath 3.1 function 'root' is provided a sequence "
																							    				     + "as argument, with size not "
																							    				     + "equal to one.", srcLocator);  
		    	   }
		       }
		       		       
		       if (xObj0 instanceof XMLNodeCursorImpl) {
		    	   XMLNodeCursorImpl xmlNodeCursorImpl = (XMLNodeCursorImpl)xObj0;

		    	   if (xmlNodeCursorImpl.getLength() == 1) {
		    		   DTMCursorIterator dtmCursorIterator = xmlNodeCursorImpl.iter();

		    		   nextNode = dtmCursorIterator.nextNode(); 
		    	   }		    	  
		    	   else {
		    		   throw new TransformerException("XPDY0002: An XPath 3.1 function 'root' is provided an xdm node sequence "
																									    				       + "argument, with size not "
																									    				       + "equal to one.", srcLocator); 
		    	   }
		       }
		       else {
		    	   throw new TransformerException("XPTY0004: An XPath 3.1 function 'root' is provided an argument that is not a node.", srcLocator);  
		       }
		   }
		   else {
			   XObject xpath3CtxtItem = xctxt.getXPath3ContextItem();
			   
			   if (xpath3CtxtItem != null) {
				  if (xpath3CtxtItem instanceof XMLNodeCursorImpl) {
					  XMLNodeCursorImpl xmlNodeCursorImpl = (XMLNodeCursorImpl)xpath3CtxtItem;
			    	   
			    	  if (xmlNodeCursorImpl.getLength() == 1) {
					      DTMCursorIterator dtmCursorIterator = xmlNodeCursorImpl.iter();
					       
					      nextNode = dtmCursorIterator.nextNode(); 
			    	  }			    	  
			    	  else {
			    		  throw new TransformerException("XPDY0002: An XPath 3.1 function 'root' uses a context item which "
			    		   		                                                                                           + "is an xdm node sequence, "
			    		   		                                                                                           + "with size not equal to one.", srcLocator); 
			    	  } 
				  }
				  else {
					  throw new TransformerException("XPTY0004: An XPath 3.1 function 'root' uses a context item that is not a node.", srcLocator);
				  }
			   }
			   else {
				  nextNode = xctxt.getCurrentNode(); 
			   }
		   }
		   
		   if (nextNode != DTM.NULL) {		       
			   DTM dtm = xctxt.getDTM(nextNode);		       
		       
			   int docRoot = dtm.getDocumentRoot(nextNode);
			   
		       result = new XMLNodeCursorImpl(docRoot, xctxt);
		   }
		   else {			   
			   throw new TransformerException("XPDY0002: An XPath 3.1 function 'root' is invoked, either without an "
																						                            + "xdm node argument, or an XPath "
																						                            + "context item which is not a node or is absent.", srcLocator);
		   }
		    
		   return result; 		    
	   }
	   
}
