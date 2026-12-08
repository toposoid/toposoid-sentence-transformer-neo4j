/*
 * Copyright (C) 2025  Linked Ideal LLC.[https://linked-ideal.com/]
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as
 * published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.ideal.linked.toposoid.sentence.transformer.neo4j

import com.ideal.linked.toposoid.common.TransversalState
import com.ideal.linked.toposoid.knowledgebase.regist.model._
import com.ideal.linked.toposoid.protocol.model.neo4j.Neo4jRecords
import com.ideal.linked.toposoid.protocol.model.parser.{KnowledgeForParser, KnowledgeSentenceSetForParser}
import com.ideal.linked.toposoid.sentence.transformer.neo4j.TestUtilsEx.getAnalyzedPropositionSet
//import io.jvm.uuid.UUID
import org.scalatest.flatspec.AnyFlatSpec
import org.scalatest.{BeforeAndAfter, BeforeAndAfterAll}
import play.api.libs.json.Json
import com.ideal.linked.common.DeploymentConverter.conf
import com.ideal.linked.toposoid.common.security.RsaUtils
import com.ideal.linked.toposoid.protocol.model.redis.KeyValueStoreInfo
import com.ideal.linked.toposoid.common.ToposoidUtils

class Sentence2Neo4JTransformerImageEnglishTest extends AnyFlatSpec with BeforeAndAfter with BeforeAndAfterAll {

  val apiToken = "hauApeYNdWgUg4Td0mT38d/TKx1hWX2QdbRc2kXPRi7iYIW9X+SmhnmivFuiPsLNOzaeIDPCpopZaMQE8JCkAA=="
  val transversalStateOnInitialState = TransversalState(userId="ossuser", username="guest", roleId=0, csrfToken = RsaUtils.encrypt("ossuser"+apiToken))
  val transversalState = TransversalState(userId="ossuser", username="guest", roleId=0, csrfToken = apiToken)
  val transversalStateStr = Json.toJson(transversalState).toString

  before {
    TestUtilsEx.deleteNeo4JAllData(transversalState)
  }

  override def beforeAll(): Unit = {
    val tokenInfo = KeyValueStoreInfo(identifier = transversalState.userId, key = "TOPOSOID_API_TOKEN", value = "")
    val responseJson = ToposoidUtils.callComponent(
      Json.toJson(tokenInfo).toString(),
      conf.getString("TOPOSOID_IN_MEMORY_DB_WEB_HOST"),
      conf.getString("TOPOSOID_IN_MEMORY_DB_WEB_PORT"),
      "getData",
      transversalStateOnInitialState)    
    TestUtilsEx.deleteNeo4JAllData(transversalState)
  }

  override def afterAll(): Unit = {
    TestUtilsEx.deleteNeo4JAllData(transversalState)
    val tokenInfo = KeyValueStoreInfo(identifier = transversalState.userId, key = "TOPOSOID_API_TOKEN", value = "")
    val responseJson = ToposoidUtils.callComponent(
      Json.toJson(tokenInfo).toString(),
      conf.getString("TOPOSOID_IN_MEMORY_DB_WEB_HOST"),
      conf.getString("TOPOSOID_IN_MEMORY_DB_WEB_PORT"),
      "removeData",
      transversalState)    
  }
  
  "The list of local claim images" should "be properly registered in the knowledge database and searchable." in {
    val reference1 = Reference(url = "http://images.cocodataset.org/val2017/000000039769.jpg", surface = "cats", surfaceIndex = 3, isWholeSentence = false, originalUrlOrReference = "")
    val referenceImage1 = ImageReference(reference = reference1, x = 0, y = 0, width = 128, height = 128)
    val featureId1 = java.util.UUID.randomUUID().toString
    val knowledgeForImage1 = KnowledgeForImage(featureId1, referenceImage1)

    val reference2 = Reference(url = "http://images.cocodataset.org/train2017/000000428746.jpg", surface = "dog", surfaceIndex = 3, isWholeSentence = false, originalUrlOrReference = "")
    val referenceImage2 = ImageReference(reference = reference2, x = 0, y = 0, width = 128, height = 128)
    val featureId2 = java.util.UUID.randomUUID().toString
    val knowledgeForImage2 = KnowledgeForImage(featureId2, referenceImage2)


    val knowledgeList = List(
      KnowledgeForParser(java.util.UUID.randomUUID().toString, java.util.UUID.randomUUID().toString, Knowledge("There are two cats.", "en_US", "{}", false, List(knowledgeForImage1))),
      KnowledgeForParser(java.util.UUID.randomUUID().toString, java.util.UUID.randomUUID().toString, Knowledge("There is a dog.", "en_US" ,"{}", false, List(knowledgeForImage2)))
    )

    val knowledgeSentenceSetForParser = KnowledgeSentenceSetForParser(List.empty[KnowledgeForParser], List.empty[PropositionRelation], knowledgeList, List.empty[PropositionRelation])
    Sentence2Neo4jTransformer.createGraph(getAnalyzedPropositionSet(knowledgeSentenceSetForParser, transversalState),transversalState)

    val result: Neo4jRecords = TestUtilsEx.executeQueryAndReturn("""MATCH x = (:ImageNode{url:'http://images.cocodataset.org/val2017/000000039769.jpg'})-[:ImageEdge]->(:ClaimNode{surface:'cats'}) RETURN x """, transversalState)
     assert(result.records.size == 1)

    val result2:  Neo4jRecords =  TestUtilsEx.executeQueryAndReturn("""MATCH x = (:ImageNode{url:'http://images.cocodataset.org/train2017/000000428746.jpg'})-[:ImageEdge]->(:ClaimNode{surface:'dog'}) RETURN x """, transversalState)
    assert(result2 .records.size == 1)
  }

  "The list of local premise and claim images" should "be properly registered in the knowledge database and searchable." in {
    val reference1 = Reference(url = "http://images.cocodataset.org/val2017/000000039769.jpg", surface = "cats", surfaceIndex = 3, isWholeSentence = false, originalUrlOrReference = "")
    val referenceImage1 = ImageReference(reference = reference1, x = 0, y = 0, width = 128, height = 128)
    val featureId1 = java.util.UUID.randomUUID().toString
    val knowledgeForImage1 = KnowledgeForImage(featureId1, referenceImage1)

    val reference2 = Reference(url = "http://images.cocodataset.org/train2017/000000428746.jpg", surface = "dog", surfaceIndex = 3, isWholeSentence = false, originalUrlOrReference = "")
    val referenceImage2 = ImageReference(reference = reference2, x = 0, y = 0, width = 128, height = 128)
    val featureId2 = java.util.UUID.randomUUID().toString
    val knowledgeForImage2 = KnowledgeForImage(featureId2, referenceImage2)


    val knowledgePremiseList = List(
      KnowledgeForParser(java.util.UUID.randomUUID().toString, java.util.UUID.randomUUID().toString, Knowledge("There are two cats.", "en_US", "{}", false, List(knowledgeForImage1))),
    )

    val knowledgeClaimList = List(
      KnowledgeForParser(java.util.UUID.randomUUID().toString, java.util.UUID.randomUUID().toString, Knowledge("There is a dog.", "en_US", "{}", false, List(knowledgeForImage2)))
    )
    val knowledgeSentenceSetForParser = KnowledgeSentenceSetForParser(knowledgePremiseList, List.empty[PropositionRelation], knowledgeClaimList, List.empty[PropositionRelation])
    Sentence2Neo4jTransformer.createGraph(getAnalyzedPropositionSet(knowledgeSentenceSetForParser, transversalState),transversalState)

    val result:  Neo4jRecords =  TestUtilsEx.executeQueryAndReturn("""MATCH x = (:ImageNode{url:'http://images.cocodataset.org/val2017/000000039769.jpg'})-[:ImageEdge]->(:PremiseNode{surface:'cats'}) RETURN x """, transversalState)
     assert(result.records.size == 1)

    val result2:  Neo4jRecords =  TestUtilsEx.executeQueryAndReturn("""MATCH x = (:ImageNode{url:'http://images.cocodataset.org/train2017/000000428746.jpg'})-[:ImageEdge]->(:ClaimNode{surface:'dog'}) RETURN x """, transversalState)
    assert(result2 .records.size == 1)

  }

  "The list of semi-global claim images" should "be properly registered in the knowledge database and searchable." in {

    val reference1 = Reference(url = "http://images.cocodataset.org/val2017/000000039769.jpg", surface = "", surfaceIndex = 0, isWholeSentence = true, originalUrlOrReference = "")
    val referenceImage1 = ImageReference(reference = reference1, x = 0, y = 0, width = 128, height = 128)
    val featureId1 = java.util.UUID.randomUUID().toString
    val knowledgeForImage1 = KnowledgeForImage(featureId1, referenceImage1)

    val reference2 = Reference(url = "http://images.cocodataset.org/train2017/000000428746.jpg", surface = "", surfaceIndex = 0, isWholeSentence = true, originalUrlOrReference = "")
    val referenceImage2 = ImageReference(reference = reference2, x = 0, y = 0, width = 128, height = 128)
    val featureId2 = java.util.UUID.randomUUID().toString
    val knowledgeForImage2 = KnowledgeForImage(featureId2, referenceImage2)


    val knowledgeList = List(
      KnowledgeForParser(java.util.UUID.randomUUID().toString, java.util.UUID.randomUUID().toString, Knowledge("There are two cats.", "en_US", "{}", false, List(knowledgeForImage1))),
      KnowledgeForParser(java.util.UUID.randomUUID().toString, java.util.UUID.randomUUID().toString, Knowledge("There is a dog.", "en_US", "{}", false, List(knowledgeForImage2)))
    )

    val knowledgeSentenceSetForParser = KnowledgeSentenceSetForParser(List.empty[KnowledgeForParser], List.empty[PropositionRelation], knowledgeList, List.empty[PropositionRelation])
    Sentence2Neo4jTransformer.createGraph(getAnalyzedPropositionSet(knowledgeSentenceSetForParser, transversalState), transversalState)

    val result:  Neo4jRecords =  TestUtilsEx.executeQueryAndReturn("""MATCH x = (:ImageNode{url:'http://images.cocodataset.org/val2017/000000039769.jpg'})-[:ImageEdge]->(:SemiGlobalClaimNode{sentence:'There are two cats.'}) RETURN x """, transversalState)
     assert(result.records.size == 1)

    val result2:  Neo4jRecords =  TestUtilsEx.executeQueryAndReturn("""MATCH x = (:ImageNode{url:'http://images.cocodataset.org/train2017/000000428746.jpg'})-[:ImageEdge]->(:SemiGlobalClaimNode{sentence:'There is a dog.'}) RETURN x """, transversalState)
    assert(result2 .records.size == 1)

  }

  "The list of semi-global premise and claim images" should "be properly registered in the knowledge database and searchable." in {

    val reference1 = Reference(url = "http://images.cocodataset.org/val2017/000000039769.jpg", surface = "", surfaceIndex = 0, isWholeSentence = true, originalUrlOrReference = "")
    val referenceImage1 = ImageReference(reference = reference1, x = 0, y = 0, width = 128, height = 128)
    val featureId1 = java.util.UUID.randomUUID().toString
    val knowledgeForImage1 = KnowledgeForImage(featureId1, referenceImage1)

    val reference2 = Reference(url = "http://images.cocodataset.org/train2017/000000428746.jpg", surface = "", surfaceIndex = 0, isWholeSentence = true, originalUrlOrReference = "")
    val referenceImage2 = ImageReference(reference = reference2, x = 0, y = 0, width = 128, height = 128)
    val featureId2 = java.util.UUID.randomUUID().toString
    val knowledgeForImage2 = KnowledgeForImage(featureId2, referenceImage2)


    val knowledgePremiseList = List(
      KnowledgeForParser(java.util.UUID.randomUUID().toString, java.util.UUID.randomUUID().toString, Knowledge("There are two cats.", "en_US", "{}", false, List(knowledgeForImage1))),
    )

    val knowledgeClaimList = List(
      KnowledgeForParser(java.util.UUID.randomUUID().toString, java.util.UUID.randomUUID().toString, Knowledge("There is a dog.", "en_US", "{}", false, List(knowledgeForImage2)))
    )
    val knowledgeSentenceSetForParser = KnowledgeSentenceSetForParser(knowledgePremiseList, List.empty[PropositionRelation], knowledgeClaimList, List.empty[PropositionRelation])
    Sentence2Neo4jTransformer.createGraph(getAnalyzedPropositionSet(knowledgeSentenceSetForParser, transversalState), transversalState)


    val result:  Neo4jRecords =  TestUtilsEx.executeQueryAndReturn("""MATCH x = (:ImageNode{url:'http://images.cocodataset.org/val2017/000000039769.jpg'})-[:ImageEdge]->(:SemiGlobalPremiseNode{sentence:'There are two cats.'}) RETURN x """, transversalState)
     assert(result.records.size == 1)

    val result2:  Neo4jRecords =  TestUtilsEx.executeQueryAndReturn("""MATCH x = (:ImageNode{url:'http://images.cocodataset.org/train2017/000000428746.jpg'})-[:ImageEdge]->(:SemiGlobalClaimNode{sentence:'There is a dog.'}) RETURN x """, transversalState)
    assert(result2 .records.size == 1)

  }

}
