11/22/2025
Afif Khaja
Demo project - fully functional

Use a large language model (Meta Llama 3.2) to evaluate claims. User interacts with the application in plain English.
  
	$ curl -X POST http://<aws ec2 ip address>:8080/claims -H "Content-Type: text/plain" -d "My house burned down in a fire."

	{"createdAt":"2025-11-22T13:50:52.8515886"
		,"decision":"NEEDS_REVIEW"
		,"description":"My house burned down in a fire."
		,"id":1
		,"rationale":"The claim involves a fire, which is a significant and potentially catastrophic event, 
			requiring further review to verify details and coverage."
		,"severity":"HIGH"
	}
