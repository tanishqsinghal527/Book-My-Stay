--show all property inside elastic search

http://localhost:9200/property/_search 

--start containers

docker start zookeeper

docker start kafka

docker start redis

docker start elasticsearch

-- to stop all

docker stop elasticsearch redis kafka zookeeper

-- command to start or download elasticSearch if not present of correct 
--version that works with my current version of springboot

docker rm elasticsearch && docker run -d --name elasticsearch -p 
9200:9200 -e "discovery.type=single-node" -e "xpack.security.enabled=false" 
docker.elastic.co/elasticsearch/elasticsearch:9.2.6

--command to empty redis cache

docker exec -it redis redis-cli FLUSHALL

-- to start frontend on powershell write from D:\AirbnbRetry\airbnb\frontend
& "C:\Users\DELL\.cache\codex-runtimes\codex-primary-runtime\dependencies\node\bin\node.exe" server.js