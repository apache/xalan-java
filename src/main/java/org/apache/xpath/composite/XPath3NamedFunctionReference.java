/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 * 
 *      http://www.apache.org/licenses/LICENSE-2.0
 * 
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.apache.xpath.composite;

import javax.xml.transform.TransformerException;

import org.apache.xalan.templates.ElemFunction;
import org.apache.xalan.templates.StylesheetRoot;
import org.apache.xpath.ExpressionOwner;
import org.apache.xpath.XPathContext;
import org.apache.xpath.XPathVisitor;
import org.apache.xpath.objects.XObject;

/**
 * Class definition, to implement an XPath 3.1 named function 
 * reference expression. An object of this class, represents an 
 * XPath named function reference, corresponding to an XPath 
 * built-in function and XSL stylesheet function. An object of this
 * class, is also an xdm function item.
 * 
 * @author Mukul Gandhi <mukulg@apache.org>
 * 
 * @xsl.usage advanced
 */
public class XPath3NamedFunctionReference extends XObject {

	private static final long serialVersionUID = -2448144139309343329L;
	
	/**
	 * An XSL function local name.
	 */
	private String m_funcLocalName = null;
	
	/**
	 * An XSL function namespace. May be null.
	 */
	private String m_funcNamespace = null;
	
	/**
	 * Function's run-time arity value.
	 */
	private Short m_run_time_arity;
	
	/**
	 * XPath function fn:concat's run-time arity value.
	 */
	private int m_fn_concat_run_time_arity;
	
	/**
	 * An XSL stylesheet function object reference.
	 */
	private ElemFunction m_elemFunction = null;
	
	/**
	 * An XSL StylesheetRoot object reference.
	 */
	private StylesheetRoot m_stylesheetRoot = null;
	

	@Override
    public XObject execute(XPathContext xctxt) throws TransformerException {
		// no op
		return null;
    }

	public String getFuncNamespace() {
		return m_funcNamespace;
	}

	public void setFuncNamespace(String funcNamespace) {
		this.m_funcNamespace = funcNamespace;
	}

	public String getFuncLocalName() {
		return m_funcLocalName;
	}

	public void setFuncLocalName(String funcLocalName) {
		this.m_funcLocalName = funcLocalName;
	}

	public Short getRuntimeArity() {
		return m_run_time_arity;
	}

	public void setRuntimeArity(Short arity) {
		this.m_run_time_arity = arity;
	}
	
	public int getFnConcatRuntimeArity() {
		return m_fn_concat_run_time_arity;
	}

	public void setFnConcatRuntimeArity(int concatArity) {
		this.m_fn_concat_run_time_arity = concatArity;
	}

	public ElemFunction getXslStylesheetFunction() {
		return m_elemFunction; 
	}
	
	public void setXslStylesheetFunction(ElemFunction elemFunction, StylesheetRoot stylesheetRoot) {
		m_elemFunction = elemFunction;
		m_stylesheetRoot = stylesheetRoot;
	}
	
	public StylesheetRoot getXslStylesheetRoot() {
		return m_stylesheetRoot; 
	}
	
	public void callVisitors(ExpressionOwner owner, XPathVisitor visitor) {
        // no op
    }
    
    public int getType() {
        return CLASS_FUNCTION_ITEM;
    }

}
