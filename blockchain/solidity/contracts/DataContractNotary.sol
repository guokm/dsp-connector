// SPDX-License-Identifier: MIT
pragma solidity ^0.8.0;

/**
 * @title DataContractNotary
 * @dev 数据合约存证合约
 * 当 EDC 连接器端完成数据协商与实际的数据分发后，记录交易流水（不可抵赖保证）
 */
contract DataContractNotary {
    address public owner;
    mapping(address => bool) public recorders;
    
    struct TransferLog {
        string contractId;    // EDC 协商产生的数据协议 ID
        string providerDid;   // 提供方 DID
        string consumerDid;   // 消费者 DID
        string dataHash;      // 数据文件 / 数据结果的 SHA256 哈希
        uint256 timestamp;    // 发起或完成时戳
        bool isCompleted;     // 传输是否已核验完成
    }

    // 根据合约ID对应其传输状态日志
    mapping(string => TransferLog) public transferLogs;

    // 事件
    event TransferInitiated(string indexed contractId, string providerDid, string consumerDid);
    event TransferCompleted(string indexed contractId, string dataHash);
    event RecorderUpdated(address indexed recorder, bool enabled);
    event OwnershipTransferred(address indexed previousOwner, address indexed newOwner);

    modifier onlyOwner() {
        require(msg.sender == owner, "Only owner can perform this action");
        _;
    }

    modifier onlyRecorder() {
        require(recorders[msg.sender], "Only authorized recorder can perform this action");
        _;
    }

    constructor() {
        owner = msg.sender;
        recorders[msg.sender] = true;
        emit RecorderUpdated(msg.sender, true);
    }

    function setRecorder(address _recorder, bool _enabled) public onlyOwner {
        require(_recorder != address(0), "Recorder must be a valid address");
        recorders[_recorder] = _enabled;
        emit RecorderUpdated(_recorder, _enabled);
    }

    function transferOwnership(address _newOwner) public onlyOwner {
        require(_newOwner != address(0), "New owner must be a valid address");
        emit OwnershipTransferred(owner, _newOwner);
        owner = _newOwner;
    }

    // 发起数据交易记录 (一般由 EDC Negotiation 成功后挂起)
    function initiateTransfer(
        string memory _contractId, 
        string memory _providerDid, 
        string memory _consumerDid
    ) public onlyRecorder {
        require(bytes(_contractId).length > 0, "Contract ID must not be empty");
        require(bytes(transferLogs[_contractId].contractId).length == 0, "Transfer already initiated");
        
        transferLogs[_contractId] = TransferLog({
            contractId: _contractId,
            providerDid: _providerDid,
            consumerDid: _consumerDid,
            dataHash: "",
            timestamp: block.timestamp,
            isCompleted: false
        });
        
        emit TransferInitiated(_contractId, _providerDid, _consumerDid);
    }

    // 完成数据传输 (一般由 EDC 数据面传输结束后，消费者提供并签名哈希调用)
    function completeTransfer(string memory _contractId, string memory _dataHash) public onlyRecorder {
        TransferLog storage logDetails = transferLogs[_contractId];
        
        require(!logDetails.isCompleted, "Transfer log is already completed");
        require(bytes(logDetails.providerDid).length > 0, "Transfer has not been initiated");
        require(bytes(_dataHash).length > 0, "Data hash must not be empty");
        
        logDetails.dataHash = _dataHash;
        logDetails.isCompleted = true;
        logDetails.timestamp = block.timestamp;
        
        emit TransferCompleted(_contractId, _dataHash);
    }
}
